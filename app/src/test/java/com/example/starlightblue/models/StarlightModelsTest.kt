package com.example.starlightblue.models

import org.junit.Assert.*
import org.junit.Test

class StarlightModelsTest {

    @Test
    fun testAccountSerialization() {
        val account = Account(
            id = "acc_1",
            name = "Main Checking",
            type = "Checking",
            balance = 1500.50,
            initialBalance = 1000.0,
            currency = "USD",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        val json = account.toJson()
        val decoded = Account.fromJson(json)
        assertEquals(account, decoded)
    }

    @Test
    fun testTransactionSerialization() {
        val tx = TransactionItem("tx_1", "acc_1", "Groceries", 50.25, false, "Food", 1000L, "Supermarket")
        val json = tx.toJson()
        val decoded = TransactionItem.fromJson(json)
        assertEquals(tx, decoded)
    }

    @Test
    fun testNoteSerialization() {
        val note = NoteItem("note_1", "Meeting Notes", "Discussed project plans", "Work", true, false, "#087BFF", 1000L, 2000L)
        val json = note.toJson()
        val decoded = NoteItem.fromJson(json)
        assertEquals(note, decoded)
    }

    @Test
    fun testReminderSerialization() {
        val reminder = ReminderItem("rem_1", "Buy Milk", "Get 2% milk", 5000L, false, "HIGH", "NONE", 1000L)
        val json = reminder.toJson()
        val decoded = ReminderItem.fromJson(json)
        assertEquals(reminder, decoded)
    }

    @Test
    fun testCalendarEventSerialization() {
        val event = CalendarEventItem("evt_1", "Team Sync", "Weekly review", "Zoom", 1000L, 2000L, false, "Work", null, "#FF0000", 500L, false, "NONE")
        val json = event.toJson()
        val decoded = CalendarEventItem.fromJson(json)
        assertEquals(event, decoded)
    }

    @Test
    fun testJournalEntrySerialization() {
        val entry = JournalEntryItem("j_1", "Great Day", "Felt very productive", "Happy", "Sunny", "Home", "Personal", 1000L, 2000L, false, false, "Vintage Paper")
        val json = entry.toJson()
        val decoded = JournalEntryItem.fromJson(json)
        assertEquals(entry, decoded)
    }

    @Test
    fun testJournalPhotoSerialization() {
        val photo = JournalPhotoItem("p_1", "j_1", "content://media/1", "Sunset", 1000L, 20f, 20f, 170f, 180f, 0f, 0)
        val json = photo.toJson()
        val decoded = JournalPhotoItem.fromJson(json)
        assertEquals(photo, decoded)
    }

    @Test
    fun testScrapbookObjectSerialization() {
        val obj = ScrapbookObjectItem("obj_1", "j_1", "STICKER", "⭐ Star", 50f, 60f, 100f, 100f, 15f, 1, "#14213D")
        val json = obj.toJson()
        val decoded = ScrapbookObjectItem.fromJson(json)
        assertEquals(obj, decoded)
    }

    @Test
    fun testAlarmSerialization() {
        val alarm = AlarmItem("alarm_1", "07:30", 7, 30, "Morning Alarm", true, "[1,2,3,4,5]", "content://ringtone/1", true)
        val json = alarm.toJson()
        val decoded = AlarmItem.fromJson(json)
        assertEquals(alarm, decoded)
    }
}
