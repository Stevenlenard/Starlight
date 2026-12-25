package com.example.starlightblue.services

import android.content.Context
import android.content.SharedPreferences

class LocalStorageService(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("starlight_local_prefs", Context.MODE_PRIVATE)

    fun setThemeMode(mode: String) {
        prefs.edit().putString("starlight_theme_mode", mode).apply()
    }

    fun getThemeMode(): String {
        val mode = prefs.getString("starlight_theme_mode", "sapphire") ?: "sapphire"
        return if (mode == "vangogh") "sapphire" else mode
    }

    fun setFinancialPrivacy(isPrivate: Boolean) {
        prefs.edit().putBoolean("financial_privacy_cover", isPrivate).apply()
    }

    fun isFinancialPrivate(): Boolean {
        return prefs.getBoolean("financial_privacy_cover", false)
    }

    fun setMasterNotif(enabled: Boolean) { prefs.edit().putBoolean("notif_master", enabled).apply() }
    fun isMasterNotif(): Boolean = prefs.getBoolean("notif_master", true)

    fun setReminderNotif(enabled: Boolean) { prefs.edit().putBoolean("notif_reminder", enabled).apply() }
    fun isReminderNotif(): Boolean = prefs.getBoolean("notif_reminder", true)

    fun setCalendarNotif(enabled: Boolean) { prefs.edit().putBoolean("notif_calendar", enabled).apply() }
    fun isCalendarNotif(): Boolean = prefs.getBoolean("notif_calendar", true)

    fun setAlarmNotif(enabled: Boolean) { prefs.edit().putBoolean("notif_alarm", enabled).apply() }
    fun isAlarmNotif(): Boolean = prefs.getBoolean("notif_alarm", true)

    fun setTimerNotif(enabled: Boolean) { prefs.edit().putBoolean("notif_timer", enabled).apply() }
    fun isTimerNotif(): Boolean = prefs.getBoolean("notif_timer", true)

    fun setSoundEnabled(enabled: Boolean) { prefs.edit().putBoolean("sound_enabled", enabled).apply() }
    fun isSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)

    fun setVibrationEnabled(enabled: Boolean) { prefs.edit().putBoolean("vibration_enabled", enabled).apply() }
    fun isVibrationEnabled(): Boolean = prefs.getBoolean("vibration_enabled", true)

    fun saveNoteDraft(title: String, content: String, category: String?, color: String?) {
        prefs.edit()
            .putString("draft_title", title)
            .putString("draft_content", content)
            .putString("draft_category", category)
            .putString("draft_color", color)
            .putLong("draft_timestamp", System.currentTimeMillis())
            .apply()
    }

    fun getNoteDraft(): NoteDraft? {
        val title = prefs.getString("draft_title", "") ?: ""
        val content = prefs.getString("draft_content", "") ?: ""
        val category = prefs.getString("draft_category", "General")
        val color = prefs.getString("draft_color", "#087BFF")
        val timestamp = prefs.getLong("draft_timestamp", 0L)
        if (title.isBlank() && content.isBlank()) return null
        return NoteDraft(title, content, category, color, timestamp)
    }

    fun clearNoteDraft() {
        prefs.edit()
            .remove("draft_title")
            .remove("draft_content")
            .remove("draft_category")
            .remove("draft_color")
            .remove("draft_timestamp")
            .apply()
    }

    fun saveJournalDraft(title: String, content: String, mood: String?, weather: String?, location: String?, category: String?) {
        prefs.edit()
            .putString("journal_draft_title", title)
            .putString("journal_draft_content", content)
            .putString("journal_draft_mood", mood)
            .putString("journal_draft_weather", weather)
            .putString("journal_draft_location", location)
            .putString("journal_draft_category", category)
            .putLong("journal_draft_timestamp", System.currentTimeMillis())
            .apply()
    }

    fun getJournalDraft(): JournalDraft? {
        val title = prefs.getString("journal_draft_title", "") ?: ""
        val content = prefs.getString("journal_draft_content", "") ?: ""
        val mood = prefs.getString("journal_draft_mood", null)
        val weather = prefs.getString("journal_draft_weather", null)
        val location = prefs.getString("journal_draft_location", null)
        val category = prefs.getString("journal_draft_category", "Personal")
        val timestamp = prefs.getLong("journal_draft_timestamp", 0L)
        if (title.isBlank() && content.isBlank()) return null
        return JournalDraft(title, content, mood, weather, location, category, timestamp)
    }

    fun clearJournalDraft() {
        prefs.edit()
            .remove("journal_draft_title")
            .remove("journal_draft_content")
            .remove("journal_draft_mood")
            .remove("journal_draft_weather")
            .remove("journal_draft_location")
            .remove("journal_draft_category")
            .remove("journal_draft_timestamp")
            .apply()
    }
}

data class NoteDraft(
    val title: String,
    val content: String,
    val category: String?,
    val color: String?,
    val timestamp: Long
)

data class JournalDraft(
    val title: String,
    val content: String,
    val mood: String?,
    val weather: String?,
    val location: String?,
    val category: String?,
    val timestamp: Long
)
