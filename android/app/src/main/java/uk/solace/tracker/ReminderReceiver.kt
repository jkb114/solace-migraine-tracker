package uk.solace.tracker

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: "evening_checkin"
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Solace Check-in"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Tap to open your quiet daily log."

        // Reschedule tomorrow's daily alarm immediately
        if (type != "med_followup") {
            ReminderScheduler.scheduleNextOccurrenceForType(context, type)
        }

        if (!ReminderScheduler.hasNotificationPermission(context)) return

        val notifId = when (type) {
            "morning_sleep" -> 5101
            "evening_checkin" -> 5102
            "midday_nap" -> 5103
            "med_followup" -> 5104
            else -> 5100
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderScheduler.EXTRA_SOLACE_ACTION, type)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_solace)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setColor(0xFF78C7B2.toInt())
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notif)
        } catch (_: SecurityException) {
        }
    }
}
