package com.example.starlightblue.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Account(
    val id: String,
    val name: String,
    val type: String, // "Bank Account", "GCash", "Maya", "Cash Wallet", "Savings", "Credit"
    val balance: Double,
    val initialBalance: Double = 0.0,
    val currency: String = "USD",
    val color: String? = "#087BFF",
    val icon: String? = "account_balance",
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): Account = Json.decodeFromString(json)
    }
}

@Serializable
data class TransactionItem(
    val id: String,
    val accountId: String,
    val title: String,
    val amount: Double,
    val isIncome: Boolean,
    val category: String?,
    val timestamp: Long,
    val notes: String?,
    val transferTargetAccountId: String? = null
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): TransactionItem = Json.decodeFromString(json)
    }
}

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val category: String?,
    val isPinned: Boolean = false,
    val showOnDashboard: Boolean = false,
    val color: String? = "#087BFF",
    val timestamp: Long,
    val updatedAt: Long
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): NoteItem = Json.decodeFromString(json)
    }
}

@Serializable
data class ReminderItem(
    val id: String,
    val title: String,
    val description: String?,
    val dueTime: Long,
    val isCompleted: Boolean,
    val priority: String = "MEDIUM", // "LOW", "MEDIUM", "HIGH"
    val recurringType: String = "NONE", // "NONE", "DAILY", "WEEKLY", "MONTHLY"
    val timestamp: Long
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): ReminderItem = Json.decodeFromString(json)
    }
}

@Serializable
data class CalendarEventItem(
    val id: String,
    val title: String,
    val description: String?,
    val location: String?,
    val startTime: Long,
    val endTime: Long,
    val isAllDay: Boolean = false,
    val category: String? = "Work",
    val notificationTime: Long? = null,
    val color: String? = "#087BFF",
    val timestamp: Long,
    val isPinned: Boolean = false,
    val recurrenceType: String = "NONE"
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): CalendarEventItem = Json.decodeFromString(json)
    }
}

@Serializable
data class JournalEntryItem(
    val id: String,
    val title: String,
    val content: String,
    val mood: String?,
    val weather: String?,
    val location: String?,
    val category: String? = "Personal",
    val timestamp: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val showOnDashboard: Boolean = false,
    val backgroundStyle: String? = "Classic Notebook"
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): JournalEntryItem = Json.decodeFromString(json)
    }
}

@Serializable
data class JournalPhotoItem(
    val id: String,
    val journalId: String,
    val photoUri: String,
    val caption: String?,
    val timestamp: Long,
    val posX: Float = 20f,
    val posY: Float = 20f,
    val width: Float = 170f,
    val height: Float = 180f,
    val rotation: Float = 0f,
    val layerOrder: Int = 0
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): JournalPhotoItem = Json.decodeFromString(json)
    }
}

@Serializable
data class ScrapbookObjectItem(
    val id: String,
    val journalId: String,
    val type: String, // "PHOTO", "TEXT", "STICKER"
    val content: String,
    val posX: Float = 20f,
    val posY: Float = 20f,
    val width: Float = 170f,
    val height: Float = 180f,
    val rotation: Float = 0f,
    val layerOrder: Int = 0,
    val textStyle: String? = null,
    val pageNumber: Int = 1
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): ScrapbookObjectItem = Json.decodeFromString(json)
    }
}

@Serializable
data class AlarmItem(
    val id: String,
    val time: String, // "07:30"
    val hour: Int,
    val minute: Int,
    val label: String?,
    val isEnabled: Boolean = true,
    val daysOfWeek: String?, // JSON array or comma separated e.g. "[1,2,3,4,5]"
    val ringtoneUri: String?,
    val vibrate: Boolean = true
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): AlarmItem = Json.decodeFromString(json)
    }
}

@Serializable
data class TimerItem(
    val id: String,
    val timerName: String,
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val soundType: String = "Default",
    val vibrationEnabled: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): TimerItem = Json.decodeFromString(json)
    }
}

@Serializable
data class NotificationHistoryItem(
    val id: String,
    val title: String,
    val message: String,
    val category: String, // "REMINDER", "CALENDAR", "ALARM", "TIMER"
    val timestamp: Long,
    val isRead: Boolean = false,
    val targetRoute: String? = null
) {
    fun toJson(): String = Json.encodeToString(this)
    companion object {
        fun fromJson(json: String): NotificationHistoryItem = Json.decodeFromString(json)
    }
}
