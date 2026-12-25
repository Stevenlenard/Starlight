package com.example.starlightblue.services

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.starlightblue.MainActivity
import com.example.starlightblue.R

class TimerReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("timer_id") ?: "timer_default"
        val name = intent.getStringExtra("timer_name") ?: "Timer"
        val soundType = intent.getStringExtra("timer_sound") ?: "Default"
        val vibrate = intent.getBooleanExtra("timer_vibrate", true)

        val localStorage = LocalStorageService(context)
        if (!localStorage.isMasterNotif() || !localStorage.isTimerNotif()) return

        val soundEnabled = localStorage.isSoundEnabled() && soundType != "Silent"
        val vibrationEnabled = localStorage.isVibrationEnabled() && vibrate

        // 1. Play Sound
        if (soundEnabled) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                RingtoneManager.getRingtone(context, uri)?.play()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Trigger Device Vibrator
        if (vibrationEnabled) {
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 250, 500), -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 500, 250, 500), -1)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 3. Launch App PendingIntent
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "timer")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        // 4. High Importance Heads-Up Pop-Up Notification at Top of Screen
        val builder = NotificationCompat.Builder(context, NotificationService.CHANNEL_TIMERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏱️ Timer Finished: $name")
            .setContentText("Your countdown timer has reached zero!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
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
