package com.example.starlightblue.services

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.starlightblue.MainActivity
import com.example.starlightblue.R
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.CalendarEventItem
import com.example.starlightblue.models.ReminderItem

class NotificationService(private val context: Context) {

    companion object {
        const val CHANNEL_REMINDERS = "starlight_reminders_v2"
        const val CHANNEL_CALENDAR = "starlight_calendar_v2"
        const val CHANNEL_ALARMS = "starlight_alarms_v3"
        const val CHANNEL_TIMERS = "starlight_timers_v2"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: defaultSoundUri

            val notifAudioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .build()

            val alarmAudioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders & Tasks",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Heads-up pop-up notifications for scheduled Starlight Blue reminders and tasks"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
                setSound(defaultSoundUri, notifAudioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val calendarChannel = NotificationChannel(
                CHANNEL_CALENDAR,
                "Calendar Events",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for upcoming Starlight calendar events"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
                setSound(defaultSoundUri, notifAudioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARMS,
                "Alarms & Ring Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority heads-up pop-up alerts and ringing for scheduled alarms"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 400, 800)
                setSound(alarmSoundUri, alarmAudioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            val timerChannel = NotificationChannel(
                CHANNEL_TIMERS,
                "Timers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when countdown timers finish"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
                setSound(defaultSoundUri, notifAudioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            notificationManager.createNotificationChannel(reminderChannel)
            notificationManager.createNotificationChannel(calendarChannel)
            notificationManager.createNotificationChannel(alarmChannel)
            notificationManager.createNotificationChannel(timerChannel)
        }
    }

    fun scheduleReminder(reminder: ReminderItem) {
        val localStorage = LocalStorageService(context)
        if (!localStorage.isMasterNotif() || !localStorage.isReminderNotif()) return
        if (reminder.dueTime <= System.currentTimeMillis() || reminder.isCompleted) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("reminder_id", reminder.id)
            putExtra("reminder_title", reminder.title)
            putExtra("reminder_desc", reminder.description ?: "")
            putExtra("reminder_priority", reminder.priority)
            putExtra("reminder_recurring", reminder.recurringType)
            putExtra("reminder_due_time", reminder.dueTime)
        }

        val requestCode = reminder.id.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "reminders")
            putExtra("item_id", reminder.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            // Using setAlarmClock ensures 100% exact timing even when app is killed or device is in Doze mode
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(reminder.dueTime, showPendingIntent),
                pendingIntent
            )
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueTime, pendingIntent)
            } catch (ex: Exception) {
                ex.printStackTrace()
                alarmManager.set(AlarmManager.RTC_WAKEUP, reminder.dueTime, pendingIntent)
            }
        }
    }

    fun scheduleCalendarEvent(event: CalendarEventItem) {
        val localStorage = LocalStorageService(context)
        if (!localStorage.isMasterNotif() || !localStorage.isCalendarNotif()) return

        val notifTime = event.notificationTime ?: return
        if (notifTime <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("reminder_id", event.id)
            putExtra("reminder_title", "Event: ${event.title}")
            putExtra("reminder_desc", event.description ?: event.location ?: "Upcoming calendar event")
            putExtra("reminder_priority", "HIGH")
            putExtra("reminder_recurring", "NONE")
            putExtra("reminder_due_time", notifTime)
            putExtra("channel_type", CHANNEL_CALENDAR)
        }

        val requestCode = event.id.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "calendar")
            putExtra("item_id", event.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(notifTime, showPendingIntent),
                pendingIntent
            )
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, notifTime, pendingIntent)
            } catch (ex: Exception) {
                ex.printStackTrace()
                alarmManager.set(AlarmManager.RTC_WAKEUP, notifTime, pendingIntent)
            }
        }
    }

    fun cancelReminder(reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    @SuppressLint("MissingPermission")
    fun showNotification(title: String, message: String, id: String, channelId: String = CHANNEL_REMINDERS) {
        val localStorage = LocalStorageService(context)
        if (!localStorage.isMasterNotif()) return
        if (channelId == CHANNEL_REMINDERS && !localStorage.isReminderNotif()) return
        if (channelId == CHANNEL_CALENDAR && !localStorage.isCalendarNotif()) return

        val category = when (channelId) {
            CHANNEL_CALENDAR -> "CALENDAR"
            CHANNEL_ALARMS -> "ALARM"
            CHANNEL_TIMERS -> "TIMER"
            else -> "REMINDER"
        }
        val targetRoute = when (channelId) {
            CHANNEL_CALENDAR -> "calendar"
            CHANNEL_ALARMS -> "alarms"
            CHANNEL_TIMERS -> "timer"
            else -> "reminders"
        }
        val historyItem = com.example.starlightblue.models.NotificationHistoryItem(
            id = id,
            title = title,
            message = message,
            category = category,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            targetRoute = targetRoute
        )
        try {
            DatabaseHelper.getInstance(context).insertNotificationHistory(historyItem)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", if (channelId == CHANNEL_CALENDAR) "calendar" else "reminders")
            putExtra("item_id", id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundEnabled = localStorage.isSoundEnabled()
        val vibrationEnabled = localStorage.isVibrationEnabled()
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 500, 250, 500))
        } else {
            builder.setVibrate(longArrayOf(0))
        }

        if (soundEnabled) {
            builder.setSound(defaultSoundUri)
            builder.setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS)
        } else {
            builder.setSound(null)
        }

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(id.hashCode(), builder.build())
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
