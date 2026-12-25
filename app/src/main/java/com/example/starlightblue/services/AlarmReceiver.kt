package com.example.starlightblue.services

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.starlightblue.R

class AlarmReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("alarm_id") ?: "alarm_default"
        val label = intent.getStringExtra("alarm_label") ?: "Alarm"
        val ringtoneUriStr = intent.getStringExtra("alarm_ringtone") ?: ""
        val vibrate = intent.getBooleanExtra("alarm_vibrate", true)

        val localStorage = LocalStorageService(context)
        if (!localStorage.isMasterNotif() || !localStorage.isAlarmNotif()) return

        // 1. Launch Ringing Activity Intent
        val ringingIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("alarm_id", id)
            putExtra("alarm_label", label)
            putExtra("alarm_ringtone", ringtoneUriStr)
            putExtra("alarm_vibrate", vibrate)
        }

        try {
            context.startActivity(ringingIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. High Importance Heads-Up Pop-Up Notification at Top of Screen
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            ringingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundEnabled = localStorage.isSoundEnabled()
        val vibrationEnabled = localStorage.isVibrationEnabled() && vibrate
        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, NotificationService.CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏰ Alarm: $label")
            .setContentText("Tap to open or dismiss alarm")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)

        if (vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 800, 400, 800, 400, 800))
        } else {
            builder.setVibrate(longArrayOf(0))
        }

        if (soundEnabled) {
            builder.setSound(alarmSoundUri)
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
