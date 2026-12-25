package com.example.starlightblue.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.starlightblue.database.DatabaseHelper

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("reminder_id") ?: return
        val title = intent.getStringExtra("reminder_title") ?: "Reminder"
        val desc = intent.getStringExtra("reminder_desc") ?: ""
        val recurring = intent.getStringExtra("reminder_recurring") ?: "NONE"
        val dueTime = intent.getLongExtra("reminder_due_time", System.currentTimeMillis())
        val channelType = intent.getStringExtra("channel_type") ?: NotificationService.CHANNEL_REMINDERS

        val localStorage = LocalStorageService(context)
        if (localStorage.isMasterNotif()) {
            val notificationService = NotificationService(context)
            notificationService.showNotification(title, desc.ifBlank { "Reminder due now!" }, id, channelType)
        }

        val dbHelper = DatabaseHelper.getInstance(context)
        val reminder = dbHelper.getAllReminders().find { it.id == id }

        if (reminder != null) {
            if (recurring != "NONE") {
                val nextDueTime = when (recurring) {
                    "DAILY" -> dueTime + 24 * 3600 * 1000L
                    "WEEKLY" -> dueTime + 7 * 24 * 3600 * 1000L
                    "MONTHLY" -> dueTime + 30L * 24 * 3600 * 1000L
                    else -> dueTime + 24 * 3600 * 1000L
                }
                val updatedReminder = reminder.copy(dueTime = nextDueTime)
                dbHelper.updateReminder(updatedReminder)
                NotificationService(context).scheduleReminder(updatedReminder)
            } else {
                val updatedReminder = reminder.copy(isCompleted = true)
                dbHelper.updateReminder(updatedReminder)
            }
        }
    }
}
