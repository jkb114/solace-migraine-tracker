package uk.solace.tracker

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "solace_gentle_reminders"
    const val PREFS_NAME = "solace_reminders_prefs"
    const val EXTRA_TYPE = "solace_reminder_type"
    const val EXTRA_TITLE = "solace_reminder_title"
    const val EXTRA_BODY = "solace_reminder_body"
    const val EXTRA_SOLACE_ACTION = "solace_open_action"

    private const val REQ_MORNING = 4101
    private const val REQ_EVENING = 4102
    private const val REQ_MIDDAY = 4103
    private const val REQ_MED_FOLLOWUP = 4104
    private const val NOTIF_TEST_ID = 5000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Solace Gentle Check-ins",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Low-sensory morning sleep, evening check-in, and medication relief prompts"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 40L, 80L, 40L)
                    enableLights(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun saveAndApplyConfig(context: Context, jsonConfig: String) {
        ensureChannel(context)
        val obj = JSONObject(jsonConfig)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mornEnabled = obj.optBoolean("mornEnabled", true)
        val mornTime = obj.optString("mornTime", "08:30")
        val eveEnabled = obj.optBoolean("eveEnabled", true)
        val eveTime = obj.optString("eveTime", "21:00")
        val napEnabled = obj.optBoolean("napEnabled", false)
        val napTime = obj.optString("napTime", "13:30")
        val patientName = obj.optString("patientName", "").trim()

        prefs.edit()
            .putBoolean("mornEnabled", mornEnabled)
            .putString("mornTime", mornTime)
            .putBoolean("eveEnabled", eveEnabled)
            .putString("eveTime", eveTime)
            .putBoolean("napEnabled", napEnabled)
            .putString("napTime", napTime)
            .putString("patientName", patientName)
            .apply()

        rescheduleAllFromPrefs(context)
    }

    fun rescheduleAllFromPrefs(context: Context) {
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = (prefs.getString("patientName", "") ?: "").trim()
        val morningTitle = if (name.isNotEmpty()) "Good morning, $name" else "Good morning · Solace"

        if (prefs.getBoolean("mornEnabled", false)) {
            val time = prefs.getString("mornTime", "08:30") ?: "08:30"
            scheduleDaily(
                context = context,
                requestCode = REQ_MORNING,
                hhmm = time,
                type = "morning_sleep",
                title = morningTitle,
                body = "Tap to sync watch sleep & note how your night felt."
            )
        } else {
            cancelAlarm(context, REQ_MORNING)
        }

        if (prefs.getBoolean("eveEnabled", false)) {
            val time = prefs.getString("eveTime", "21:00") ?: "21:00"
            scheduleDaily(
                context = context,
                requestCode = REQ_EVENING,
                hhmm = time,
                type = "evening_checkin",
                title = "Solace · Quiet Evening Check-in",
                body = "Whenever you're ready, log today's head, symptoms, or work notes."
            )
        } else {
            cancelAlarm(context, REQ_EVENING)
        }

        if (prefs.getBoolean("napEnabled", false)) {
            val time = prefs.getString("napTime", "13:30") ?: "13:30"
            scheduleDaily(
                context = context,
                requestCode = REQ_MIDDAY,
                hhmm = time,
                type = "midday_nap",
                title = "Solace · Gentle Pacing Check",
                body = "Need a brief eyes-closed rest or afternoon check-in?"
            )
        } else {
            cancelAlarm(context, REQ_MIDDAY)
        }
    }

    fun scheduleNextOccurrenceForType(context: Context, type: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = (prefs.getString("patientName", "") ?: "").trim()
        val morningTitle = if (name.isNotEmpty()) "Good morning, $name" else "Good morning · Solace"
        when (type) {
            "morning_sleep" -> if (prefs.getBoolean("mornEnabled", false)) {
                scheduleDaily(
                    context,
                    REQ_MORNING,
                    prefs.getString("mornTime", "08:30") ?: "08:30",
                    "morning_sleep",
                    morningTitle,
                    "Tap to sync watch sleep & note how your night felt.",
                    forceTomorrow = true
                )
            }
            "evening_checkin" -> if (prefs.getBoolean("eveEnabled", false)) {
                scheduleDaily(
                    context,
                    REQ_EVENING,
                    prefs.getString("eveTime", "21:00") ?: "21:00",
                    "evening_checkin",
                    "Solace · Quiet Evening Check-in",
                    "Whenever you're ready, log today's head, symptoms, or work notes.",
                    forceTomorrow = true
                )
            }
            "midday_nap" -> if (prefs.getBoolean("napEnabled", false)) {
                scheduleDaily(
                    context,
                    REQ_MIDDAY,
                    prefs.getString("napTime", "13:30") ?: "13:30",
                    "midday_nap",
                    "Solace · Gentle Pacing Check",
                    "Need a brief eyes-closed rest or afternoon check-in?",
                    forceTomorrow = true
                )
            }
        }
    }

    fun scheduleMedFollowup(context: Context, medName: String, delayMinutes: Int) {
        ensureChannel(context)
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1) * 60_000L)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, "med_followup")
            putExtra(EXTRA_TITLE, "Medication Relief Check · $medName")
            putExtra(EXTRA_BODY, "How is your head feeling after taking $medName? Tap to update relief.")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_MED_FOLLOWUP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeExactOrIdleAlarm(alarmMgr, triggerAt, pi)
    }

    fun postImmediateTestNotification(context: Context, patientName: String) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SOLACE_ACTION, "morning_sleep")
        }
        val contentPi = PendingIntent.getActivity(
            context,
            NOTIF_TEST_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanName = patientName.trim()
        val shortText = if (cleanName.isNotEmpty()) {
            "Hi $cleanName, low-sensory notifications are working calmly."
        } else {
            "Your low-sensory Solace notifications are working calmly."
        }
        val longText = if (cleanName.isNotEmpty()) {
            "Hi $cleanName, your low-sensory reminders are ready. Tap any prompt to open straight into Solace."
        } else {
            "Your low-sensory reminders are ready. Tap any prompt to open straight into Solace."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_solace)
            .setContentTitle("Solace · Gentle Reminder Active")
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(longText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setColor(0xFF78C7B2.toInt())
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_TEST_ID, notif)
        } catch (_: SecurityException) {
        }
    }

    private fun scheduleDaily(
        context: Context,
        requestCode: Int,
        hhmm: String,
        type: String,
        title: String,
        body: String,
        forceTomorrow: Boolean = false
    ) {
        val parts = hhmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 21
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceTomorrow || !target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        setSafeExactOrIdleAlarm(alarmMgr, target.timeInMillis, pi)
    }

    private fun setSafeExactOrIdleAlarm(alarmMgr: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmMgr.canScheduleExactAlarms()) {
                    alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } else {
                alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmMgr.cancel(pi)
            pi.cancel()
        }
    }
}
