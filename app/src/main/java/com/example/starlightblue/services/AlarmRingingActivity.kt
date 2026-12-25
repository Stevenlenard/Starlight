package com.example.starlightblue.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.theme.StarlightBlueTheme
import java.util.*

class AlarmRingingActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val alarmId = intent.getStringExtra("alarm_id") ?: "default"
        val label = intent.getStringExtra("alarm_label") ?: "Alarm"
        val ringtoneUriStr = intent.getStringExtra("alarm_ringtone") ?: ""
        val vibrate = intent.getBooleanExtra("alarm_vibrate", true)

        try {
            val uri = if (ringtoneUriStr.isNotBlank() && ringtoneUriStr.startsWith("content://")) {
                Uri.parse(ringtoneUriStr)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            ringtone = RingtoneManager.getRingtone(this, uri)
            ringtone?.play()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (vibrate) {
            try {
                vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 500, 500), 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 500, 500, 500), 0)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        setContent {
            StarlightBlueTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AppColors.MidnightNavy
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = AppColors.StarlightBlue
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "IT'S TIME!",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.PureWhite,
                                    letterSpacing = 2.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = AppColors.IceBlue
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(64.dp))

                            // TURN OFF BUTTON
                            Button(
                                onClick = {
                                    stopAlarm()
                                    handleDismiss(alarmId)
                                    finish()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "TURN OFF",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // SNOOZE BUTTON
                            OutlinedButton(
                                onClick = {
                                    stopAlarm()
                                    handleSnooze(alarmId, label)
                                    finish()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.StarlightBlue)
                            ) {
                                Text(
                                    text = "SNOOZE (5 mins)",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun stopAlarm() {
        try {
            ringtone?.stop()
            ringtone = null
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun handleDismiss(alarmId: String) {
        val dbHelper = DatabaseHelper.getInstance(this)
        val alarm = dbHelper.getAllAlarms().find { it.id == alarmId }
        if (alarm != null) {
            val updated = alarm.copy(isEnabled = false)
            dbHelper.updateAlarm(updated)
        }
    }

    private fun handleSnooze(alarmId: String, label: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val snoozeTime = System.currentTimeMillis() + 5 * 60 * 1000L
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("alarm_id", alarmId)
            putExtra("alarm_label", "Snoozed: $label")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarm()
    }
}
