package com.example.starlightblue.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.starlightblue.database.DatabaseHelper

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            val dbHelper = DatabaseHelper.getInstance(context)
            val alarmService = AlarmService(context)
            val notificationService = NotificationService(context)

            val alarms = dbHelper.getAllAlarms()
            for (alarm in alarms) {
                if (alarm.isEnabled) {
                    alarmService.scheduleAlarm(alarm)
                }
            }

            val reminders = dbHelper.getAllReminders()
            for (reminder in reminders) {
                if (!reminder.isCompleted) {
                    notificationService.scheduleReminder(reminder)
                }
            }
        }
    }
}
