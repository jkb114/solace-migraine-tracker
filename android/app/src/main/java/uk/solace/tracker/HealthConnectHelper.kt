package uk.solace.tracker

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object HealthConnectHelper {

    private const val PROVIDER_PKG = "com.google.android.apps.healthdata"
    val SLEEP_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    private val hhmmFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun getAvailabilityStatus(context: Context): String {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PKG)) {
            HealthConnectClient.SDK_AVAILABLE -> "available"
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "needs_update"
            else -> "unavailable"
        }
    }

    suspend fun hasSleepPermission(context: Context): Boolean {
        if (getAvailabilityStatus(context) != "available") return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(SLEEP_PERMISSIONS)
        } catch (_: Exception) {
            false
        }
    }

    fun openHealthConnectSettings(context: Context) {
        try {
            val status = HealthConnectClient.getSdkStatus(context, PROVIDER_PKG)
            if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                val marketIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=$PROVIDER_PKG")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(marketIntent)
                return
            }
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PKG")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(webIntent)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun readSleepForDateJson(context: Context, dateKey: String): JSONObject {
        val result = JSONObject().put("dateKey", dateKey)
        if (getAvailabilityStatus(context) != "available") {
            return result.put("found", false).put("error", "unavailable")
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(SLEEP_PERMISSIONS)) {
            return result.put("found", false).put("error", "permission_denied")
        }

        val targetDate = try {
            LocalDate.parse(dateKey)
        } catch (_: Exception) {
            LocalDate.now()
        }
        val zone = ZoneId.systemDefault()
        // Query from 17:00 the evening before to 20:00 on targetDate to capture main overnight sleep + afternoon naps
        val windowStart = targetDate.minusDays(1).atTime(LocalTime.of(17, 0)).atZone(zone).toInstant()
        val windowEnd = targetDate.atTime(LocalTime.of(20, 0)).atZone(zone).toInstant()

        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(windowStart, windowEnd)
            )
        )

        val sessions = response.records.filter { rec ->
            val endLocalDate = rec.endTime.atZone(zone).toLocalDate()
            endLocalDate == targetDate
        }

        if (sessions.isEmpty()) {
            return result.put("found", false)
        }

        return summarizeDaySessions(dateKey, sessions, zone)
    }

    suspend fun readRecentDaysBatchJson(context: Context, days: Int): JSONObject {
        val out = JSONObject()
        if (getAvailabilityStatus(context) != "available") {
            return out.put("error", "unavailable")
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(SLEEP_PERMISSIONS)) {
            return out.put("error", "permission_denied")
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val safeDays = days.coerceIn(1, 30)
        val startDate = today.minusDays(safeDays.toLong())
        val startInstant = startDate.atTime(LocalTime.of(17, 0)).atZone(zone).toInstant()
        val endInstant = today.atTime(LocalTime.of(23, 59)).atZone(zone).toInstant()

        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
            )
        )

        val grouped = response.records.groupBy { rec ->
            rec.endTime.atZone(zone).toLocalDate().toString()
        }

        val arr = JSONArray()
        grouped.entries.sortedBy { it.key }.forEach { (dKey, list) ->
            val summary = summarizeDaySessions(dKey, list, zone)
            if (summary.optBoolean("found", false)) {
                arr.put(summary)
            }
        }
        return out.put("records", arr)
    }

    private fun summarizeDaySessions(
        dateKey: String,
        sessions: List<SleepSessionRecord>,
        zone: ZoneId
    ): JSONObject {
        // Longest session is treated as primary nocturnal sleep; shorter afternoon sessions (>=15m, starting >=11:00) become naps
        val sortedByDuration = sessions.sortedByDescending {
            Duration.between(it.startTime, it.endTime).toMinutes()
        }
        val primary = sortedByDuration.first()
        val inBedMins = Duration.between(primary.startTime, primary.endTime).toMinutes().toInt().coerceAtLeast(1)

        val bedLocal = primary.startTime.atZone(zone).toLocalTime()
        val wakeLocal = primary.endTime.atZone(zone).toLocalTime()

        var deepMins = 0
        var remMins = 0
        var lightMins = 0
        var awakeMins = 0
        var wakings = 0

        if (primary.stages.isNotEmpty()) {
            val sortedStages = primary.stages.sortedBy { it.startTime }
            sortedStages.forEachIndexed { idx, stage ->
                val mins = Duration.between(stage.startTime, stage.endTime).toMinutes().toInt().coerceAtLeast(0)
                when (stage.stage) {
                    SleepSessionRecord.STAGE_TYPE_DEEP -> deepMins += mins
                    SleepSessionRecord.STAGE_TYPE_REM -> remMins += mins
                    SleepSessionRecord.STAGE_TYPE_LIGHT,
                    SleepSessionRecord.STAGE_TYPE_SLEEPING -> lightMins += mins
                    SleepSessionRecord.STAGE_TYPE_AWAKE,
                    SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
                    SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> {
                        awakeMins += mins
                        // Count mid-sleep waking episodes >= 3 mins (excluding initial falling-asleep latency and final wake-up)
                        val isMiddle = idx > 0 && idx < sortedStages.lastIndex
                        if (isMiddle && mins >= 3) {
                            wakings++
                        }
                    }
                    else -> lightMins += mins
                }
            }
        }

        val stageTotalAsleep = deepMins + remMins + lightMins
        val asleepMins = if (stageTotalAsleep > 0) {
            stageTotalAsleep
        } else {
            (inBedMins - awakeMins).coerceAtLeast(1)
        }

        val napsArray = JSONArray()
        sortedByDuration.drop(1).forEach { extra ->
            val extraStartLocal = extra.startTime.atZone(zone).toLocalTime()
            val extraMins = Duration.between(extra.startTime, extra.endTime).toMinutes().toInt()
            if (extraMins in 15..240 && extraStartLocal.hour >= 11) {
                napsArray.put(
                    JSONObject()
                        .put("startTime", extraStartLocal.format(hhmmFormatter))
                        .put("mins", extraMins)
                )
            }
        }

        val pkg = primary.metadata.dataOrigin.packageName
        val friendlySource = mapWatchSourceLabel(pkg)

        return JSONObject()
            .put("found", true)
            .put("dateKey", dateKey)
            .put("source", friendlySource)
            .put("bedTime", bedLocal.format(hhmmFormatter))
            .put("wakeTime", wakeLocal.format(hhmmFormatter))
            .put("inBedMins", inBedMins)
            .put("asleepMins", asleepMins)
            .put("deepMins", deepMins)
            .put("remMins", remMins)
            .put("lightMins", if (stageTotalAsleep > 0) lightMins else asleepMins)
            .put("awakeMins", awakeMins)
            .put("wakings", wakings)
            .put("naps", napsArray)
    }

    private fun mapWatchSourceLabel(pkg: String): String {
        val lower = pkg.lowercase()
        return when {
            "fitbit" in lower -> "Fitbit / Pixel Watch"
            "shealth" in lower || "samsung" in lower -> "Samsung Health / Galaxy Watch"
            "garmin" in lower -> "Garmin Watch"
            "oura" in lower -> "Oura Ring"
            "withings" in lower -> "Withings"
            "zepp" in lower || "xiaomi" in lower || "huami" in lower -> "Zepp / Xiaomi Watch"
            "polar" in lower -> "Polar Watch"
            "whoop" in lower -> "WHOOP"
            "fitness" in lower || "wear" in lower -> "Google Fit / Wear OS"
            else -> "Smartwatch (Health Connect)"
        }
    }
}
