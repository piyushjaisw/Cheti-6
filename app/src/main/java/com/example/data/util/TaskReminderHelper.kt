package com.example.data.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

/**
 * Real Android local notification receiver for CHETI AI Daily Life task reminders.
 * Uses AlarmManager.setAndAllowWhileIdle (no exact-alarm restricted permission needed).
 */
class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
            ?: "CHETI AI Reminder"
        val note = intent.getStringExtra(EXTRA_NOTE)?.takeIf { it.isNotBlank() }
            ?: "Aapka scheduled task yaad dilane ke liye notification hai."
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, (System.currentTimeMillis() and 0x7FFFFFFF).toInt())

        TaskReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, TaskReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(note)
            .setStyle(NotificationCompat.BigTextStyle().bigText(note))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_NOTE = "extra_reminder_note"
        const val EXTRA_NOTIFICATION_ID = "extra_reminder_notification_id"
    }
}

object TaskReminderScheduler {
    const val CHANNEL_ID = "cheti_daily_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily Life Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Scheduled reminders for CHETI AI tasks, habits, and notes."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleReminder(
        context: Context,
        itemId: String,
        title: String,
        note: String,
        triggerAtMillis: Long,
        label: String
    ): Result<String> {
        return runCatching {
            ensureChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: error("AlarmManager is device par available nahi hai.")

            val requestCode = itemId.hashCode() and 0x7FFFFFFF
            val broadcastIntent = Intent(context, TaskReminderReceiver::class.java).apply {
                putExtra(TaskReminderReceiver.EXTRA_TITLE, title)
                putExtra(
                    TaskReminderReceiver.EXTRA_NOTE,
                    note.ifBlank { "Aapka CHETI AI reminder: $title" }
                )
                putExtra(TaskReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                broadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L),
                pendingIntent
            )
            "Notification reminder set: $label"
        }
    }
}
