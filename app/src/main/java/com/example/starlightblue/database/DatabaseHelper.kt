package com.example.starlightblue.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.starlightblue.models.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "starlight_blue.db"
        const val DATABASE_VERSION = 15

        // Tables
        const val TABLE_ACCOUNTS = "accounts"
        const val TABLE_TRANSACTIONS = "transactions"
        const val TABLE_NOTES = "notes"
        const val TABLE_REMINDERS = "reminders"
        const val TABLE_CALENDAR = "calendar_events"
        const val TABLE_JOURNAL = "journal_entries"
        const val TABLE_JOURNAL_PHOTOS = "journal_photos"
        const val TABLE_JOURNAL_SCRAPBOOK_OBJECTS = "journal_scrapbook_objects"
        const val TABLE_ALARMS = "alarms"
        const val TABLE_TIMERS = "timers"
        const val TABLE_NOTIFICATION_HISTORY = "notification_history"

        @Volatile
        private var INSTANCE: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DatabaseHelper(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        // 1. accounts
        db.execSQL("""
            CREATE TABLE $TABLE_ACCOUNTS (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                balance REAL NOT NULL,
                initial_balance REAL DEFAULT 0.0,
                currency TEXT DEFAULT 'USD',
                color TEXT,
                icon TEXT,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """)

        // 2. transactions
        db.execSQL("""
            CREATE TABLE $TABLE_TRANSACTIONS (
                id TEXT PRIMARY KEY,
                account_id TEXT NOT NULL,
                title TEXT NOT NULL,
                amount REAL NOT NULL,
                is_income INTEGER NOT NULL,
                category TEXT,
                timestamp INTEGER NOT NULL,
                notes TEXT,
                transfer_target_account_id TEXT,
                FOREIGN KEY(account_id) REFERENCES $TABLE_ACCOUNTS(id) ON DELETE CASCADE
            )
        """)

        // 3. notes
        db.execSQL("""
            CREATE TABLE $TABLE_NOTES (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                category TEXT,
                is_pinned INTEGER DEFAULT 0,
                color TEXT DEFAULT '#087BFF',
                timestamp INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """)

        // 4. reminders
        db.execSQL("""
            CREATE TABLE $TABLE_REMINDERS (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT,
                due_time INTEGER NOT NULL,
                is_completed INTEGER NOT NULL,
                priority TEXT DEFAULT 'MEDIUM',
                recurring_type TEXT DEFAULT 'NONE',
                timestamp INTEGER NOT NULL
            )
        """)

        // 5. calendar_events
        db.execSQL("""
            CREATE TABLE $TABLE_CALENDAR (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT,
                location TEXT,
                start_time INTEGER NOT NULL,
                end_time INTEGER NOT NULL,
                is_all_day INTEGER DEFAULT 0,
                category TEXT DEFAULT 'Work',
                notification_time INTEGER,
                color TEXT,
                timestamp INTEGER NOT NULL,
                is_pinned INTEGER DEFAULT 0
            )
        """)

        // 6. journal_entries
        db.execSQL("""
            CREATE TABLE $TABLE_JOURNAL (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                mood TEXT,
                weather TEXT,
                location TEXT,
                category TEXT DEFAULT 'Personal',
                timestamp INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                is_pinned INTEGER DEFAULT 0,
                show_on_dashboard INTEGER DEFAULT 0,
                background_style TEXT DEFAULT 'Classic Notebook'
            )
        """)

        // 7. journal_photos (with ON DELETE CASCADE)
        db.execSQL("""
            CREATE TABLE $TABLE_JOURNAL_PHOTOS (
                id TEXT PRIMARY KEY,
                journal_id TEXT NOT NULL,
                photo_uri TEXT NOT NULL,
                caption TEXT,
                timestamp INTEGER NOT NULL,
                pos_x REAL DEFAULT 20,
                pos_y REAL DEFAULT 20,
                width REAL DEFAULT 170,
                height REAL DEFAULT 180,
                rotation REAL DEFAULT 0,
                layer_order INTEGER DEFAULT 0,
                FOREIGN KEY(journal_id) REFERENCES $TABLE_JOURNAL(id) ON DELETE CASCADE
            )
        """)

        // 7b. journal_scrapbook_objects (Photos, Text Snippets, Stickers)
        db.execSQL("""
            CREATE TABLE $TABLE_JOURNAL_SCRAPBOOK_OBJECTS (
                id TEXT PRIMARY KEY,
                journal_id TEXT NOT NULL,
                type TEXT NOT NULL,
                content TEXT NOT NULL,
                pos_x REAL DEFAULT 20,
                pos_y REAL DEFAULT 20,
                width REAL DEFAULT 170,
                height REAL DEFAULT 180,
                rotation REAL DEFAULT 0,
                layer_order INTEGER DEFAULT 0,
                text_style TEXT,
                page_number INTEGER DEFAULT 1,
                FOREIGN KEY(journal_id) REFERENCES $TABLE_JOURNAL(id) ON DELETE CASCADE
            )
        """)

        // 8. alarms
        db.execSQL("""
            CREATE TABLE $TABLE_ALARMS (
                id TEXT PRIMARY KEY,
                time TEXT NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                label TEXT,
                is_enabled INTEGER NOT NULL,
                days_of_week TEXT,
                ringtone_uri TEXT,
                vibrate INTEGER NOT NULL
            )
        """)

        // 9. timers
        db.execSQL("""
            CREATE TABLE $TABLE_TIMERS (
                id TEXT PRIMARY KEY,
                timer_name TEXT NOT NULL,
                hours INTEGER NOT NULL,
                minutes INTEGER NOT NULL,
                seconds INTEGER NOT NULL,
                sound_type TEXT DEFAULT 'Default',
                vibration_enabled INTEGER DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """)

        // Indexes for performance
        db.execSQL("CREATE INDEX idx_transactions_account_id ON $TABLE_TRANSACTIONS(account_id)")
        db.execSQL("CREATE INDEX idx_transactions_timestamp ON $TABLE_TRANSACTIONS(timestamp)")
        db.execSQL("CREATE INDEX idx_notes_timestamp ON $TABLE_NOTES(timestamp)")
        db.execSQL("CREATE INDEX idx_notes_category ON $TABLE_NOTES(category)")
        db.execSQL("CREATE INDEX idx_reminders_due_time ON $TABLE_REMINDERS(due_time)")
        db.execSQL("CREATE INDEX idx_calendar_start_time ON $TABLE_CALENDAR(start_time)")
        db.execSQL("CREATE INDEX idx_journal_timestamp ON $TABLE_JOURNAL(timestamp)")
        db.execSQL("CREATE INDEX idx_journal_photos_journal_id ON $TABLE_JOURNAL_PHOTOS(journal_id)")
        db.execSQL("CREATE INDEX idx_scrapbook_objects_journal_id ON $TABLE_JOURNAL_SCRAPBOOK_OBJECTS(journal_id)")
        db.execSQL("CREATE INDEX idx_alarms_time ON $TABLE_ALARMS(hour, minute)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 5) {
            try { db.execSQL("ALTER TABLE $TABLE_CALENDAR ADD COLUMN is_pinned INTEGER DEFAULT 0") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL ADD COLUMN is_pinned INTEGER DEFAULT 0") } catch (e: Exception) {}
        }
        if (oldVersion < 6) {
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_TIMERS (
                        id TEXT PRIMARY KEY,
                        timer_name TEXT NOT NULL,
                        hours INTEGER NOT NULL,
                        minutes INTEGER NOT NULL,
                        seconds INTEGER NOT NULL,
                        sound_type TEXT DEFAULT 'Default',
                        vibration_enabled INTEGER DEFAULT 1,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                """)
            } catch (e: Exception) {}
        }
        if (oldVersion < 10) {
            try { db.execSQL("ALTER TABLE $TABLE_NOTES ADD COLUMN show_on_dashboard INTEGER DEFAULT 0") } catch (e: Exception) {}
        }
        if (oldVersion < 11) {
            try { db.execSQL("ALTER TABLE $TABLE_CALENDAR ADD COLUMN recurrence_type TEXT DEFAULT 'NONE'") } catch (e: Exception) {}
        }
        if (oldVersion < 12) {
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL ADD COLUMN show_on_dashboard INTEGER DEFAULT 0") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN pos_x REAL DEFAULT 20") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN pos_y REAL DEFAULT 20") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN width REAL DEFAULT 170") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN height REAL DEFAULT 180") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN rotation REAL DEFAULT 0") } catch (e: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_PHOTOS ADD COLUMN layer_order INTEGER DEFAULT 0") } catch (e: Exception) {}
        }
        if (oldVersion < 13) {
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL ADD COLUMN background_style TEXT DEFAULT 'Classic Notebook'") } catch (e: Exception) {}
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_JOURNAL_SCRAPBOOK_OBJECTS (
                        id TEXT PRIMARY KEY,
                        journal_id TEXT NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        pos_x REAL DEFAULT 20,
                        pos_y REAL DEFAULT 20,
                        width REAL DEFAULT 170,
                        height REAL DEFAULT 180,
                        rotation REAL DEFAULT 0,
                        layer_order INTEGER DEFAULT 0,
                        text_style TEXT,
                        page_number INTEGER DEFAULT 1,
                        FOREIGN KEY(journal_id) REFERENCES $TABLE_JOURNAL(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_scrapbook_objects_journal_id ON $TABLE_JOURNAL_SCRAPBOOK_OBJECTS(journal_id)")
            } catch (e: Exception) {}
        }
        if (oldVersion < 14) {
            try { db.execSQL("ALTER TABLE $TABLE_JOURNAL_SCRAPBOOK_OBJECTS ADD COLUMN page_number INTEGER DEFAULT 1") } catch (e: Exception) {}
        }
        if (oldVersion < 15) {
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_NOTIFICATION_HISTORY (
                        id TEXT PRIMARY KEY,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        category TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        is_read INTEGER DEFAULT 0,
                        target_route TEXT
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_notif_history_timestamp ON $TABLE_NOTIFICATION_HISTORY(timestamp)")
            } catch (e: Exception) {}
        }
        ensureScrapbookObjectsTable(db)
        ensureNotificationHistoryTable(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        ensureScrapbookObjectsTable(db)
        ensureNotificationHistoryTable(db)
    }

    private fun ensureNotificationHistoryTable(db: SQLiteDatabase) {
        try {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS $TABLE_NOTIFICATION_HISTORY (
                    id TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    message TEXT NOT NULL,
                    category TEXT NOT NULL,
                    timestamp INTEGER NOT NULL,
                    is_read INTEGER DEFAULT 0,
                    target_route TEXT
                )
            """)
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_notif_history_timestamp ON $TABLE_NOTIFICATION_HISTORY(timestamp)")
        } catch (e: Exception) {}
    }

    private fun ensureScrapbookObjectsTable(db: SQLiteDatabase) {
        try {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS $TABLE_JOURNAL_SCRAPBOOK_OBJECTS (
                    id TEXT PRIMARY KEY,
                    journal_id TEXT NOT NULL,
                    type TEXT NOT NULL,
                    content TEXT NOT NULL,
                    pos_x REAL DEFAULT 20,
                    pos_y REAL DEFAULT 20,
                    width REAL DEFAULT 170,
                    height REAL DEFAULT 180,
                    rotation REAL DEFAULT 0,
                    layer_order INTEGER DEFAULT 0,
                    text_style TEXT,
                    page_number INTEGER DEFAULT 1,
                    FOREIGN KEY(journal_id) REFERENCES $TABLE_JOURNAL(id) ON DELETE CASCADE
                )
            """)
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_scrapbook_objects_journal_id ON $TABLE_JOURNAL_SCRAPBOOK_OBJECTS(journal_id)")
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            db.execSQL("ALTER TABLE $TABLE_JOURNAL_SCRAPBOOK_OBJECTS ADD COLUMN page_number INTEGER DEFAULT 1")
        } catch (e: Exception) {
            // Already exists
        }
    }

    // --- CRUD Operations for Entities ---

    // 1. Accounts
    fun insertAccount(account: Account): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", account.id)
            put("name", account.name)
            put("type", account.type)
            put("balance", account.balance)
            put("initial_balance", account.initialBalance)
            put("currency", account.currency)
            put("color", account.color)
            put("icon", account.icon)
            put("created_at", account.createdAt)
            put("updated_at", account.updatedAt)
        }
        val result = db.insertWithOnConflict(TABLE_ACCOUNTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        recalculateAccountBalance(account.id)
        return result
    }

    fun getAccountById(id: String): Account? {
        val db = readableDatabase
        val cursor = db.query(TABLE_ACCOUNTS, null, "id = ?", arrayOf(id), null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                return cursorToAccount(it)
            }
        }
        return null
    }

    fun getAllAccounts(): List<Account> {
        val list = mutableListOf<Account>()
        val db = readableDatabase
        val cursor = db.query(TABLE_ACCOUNTS, null, null, null, null, null, "created_at DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToAccount(it))
            }
        }
        return list
    }

    fun updateAccount(account: Account): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", account.name)
            put("type", account.type)
            put("initial_balance", account.initialBalance)
            put("currency", account.currency)
            put("color", account.color)
            put("icon", account.icon)
            put("updated_at", account.updatedAt)
        }
        val rows = db.update(TABLE_ACCOUNTS, cv, "id = ?", arrayOf(account.id))
        recalculateAccountBalance(account.id)
        return rows
    }

    fun deleteAccount(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_ACCOUNTS, "id = ?", arrayOf(id))
    }

    private fun cursorToAccount(cursor: Cursor): Account {
        return Account(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            type = cursor.getString(cursor.getColumnIndexOrThrow("type")),
            balance = cursor.getDouble(cursor.getColumnIndexOrThrow("balance")),
            initialBalance = cursor.getDouble(cursor.getColumnIndexOrThrow("initial_balance")),
            currency = cursor.getString(cursor.getColumnIndexOrThrow("currency")),
            color = cursor.getString(cursor.getColumnIndexOrThrow("color")),
            icon = cursor.getString(cursor.getColumnIndexOrThrow("icon")),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
        )
    }

    // 2. Transactions
    fun insertTransaction(tx: TransactionItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", tx.id)
            put("account_id", tx.accountId)
            put("title", tx.title)
            put("amount", tx.amount)
            put("is_income", if (tx.isIncome) 1 else 0)
            put("category", tx.category)
            put("timestamp", tx.timestamp)
            put("notes", tx.notes)
            put("transfer_target_account_id", tx.transferTargetAccountId)
        }
        val result = db.insertWithOnConflict(TABLE_TRANSACTIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        recalculateAccountBalance(tx.accountId)
        if (!tx.transferTargetAccountId.isNullOrEmpty()) {
            recalculateAccountBalance(tx.transferTargetAccountId)
        }
        return result
    }

    fun getTransactionsByAccount(accountId: String): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_TRANSACTIONS, null, "account_id = ? OR transfer_target_account_id = ?", arrayOf(accountId, accountId), null, null, "timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToTransaction(it))
            }
        }
        return list
    }

    fun getAllTransactions(): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_TRANSACTIONS, null, null, null, null, null, "timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToTransaction(it))
            }
        }
        return list
    }

    fun getTransactionById(id: String): TransactionItem? {
        val db = readableDatabase
        val cursor = db.query(TABLE_TRANSACTIONS, null, "id = ?", arrayOf(id), null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                return cursorToTransaction(it)
            }
        }
        return null
    }

    fun deleteTransaction(id: String): Int {
        val db = writableDatabase
        val tx = getTransactionById(id)
        val rows = db.delete(TABLE_TRANSACTIONS, "id = ?", arrayOf(id))
        if (tx != null) {
            recalculateAccountBalance(tx.accountId)
            if (!tx.transferTargetAccountId.isNullOrEmpty()) {
                recalculateAccountBalance(tx.transferTargetAccountId)
            }
        }
        return rows
    }

    fun recalculateAccountBalance(accountId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(TABLE_ACCOUNTS, arrayOf("initial_balance"), "id = ?", arrayOf(accountId), null, null, null)
            var initialBalance = 0.0
            cursor.use {
                if (it.moveToFirst()) {
                    initialBalance = it.getDouble(0)
                }
            }

            // Total Income (excluding incoming transfers)
            val incomeCursor = db.rawQuery("SELECT SUM(amount) FROM $TABLE_TRANSACTIONS WHERE account_id = ? AND is_income = 1 AND (transfer_target_account_id IS NULL OR transfer_target_account_id = '')", arrayOf(accountId))
            var totalIncome = 0.0
            incomeCursor.use {
                if (it.moveToFirst()) {
                    totalIncome = it.getDouble(0)
                }
            }

            // Total Expense (excluding outgoing transfers)
            val expenseCursor = db.rawQuery("SELECT SUM(amount) FROM $TABLE_TRANSACTIONS WHERE account_id = ? AND is_income = 0 AND (transfer_target_account_id IS NULL OR transfer_target_account_id = '')", arrayOf(accountId))
            var totalExpense = 0.0
            expenseCursor.use {
                if (it.moveToFirst()) {
                    totalExpense = it.getDouble(0)
                }
            }

            // Outgoing Transfers (where account_id = this account and transfer_target_account_id is set)
            val outTransferCursor = db.rawQuery("SELECT SUM(amount) FROM $TABLE_TRANSACTIONS WHERE account_id = ? AND transfer_target_account_id IS NOT NULL AND transfer_target_account_id != ''", arrayOf(accountId))
            var outgoingTransfers = 0.0
            outTransferCursor.use {
                if (it.moveToFirst()) {
                    outgoingTransfers = it.getDouble(0)
                }
            }

            // Incoming Transfers (where transfer_target_account_id = this account)
            val inTransferCursor = db.rawQuery("SELECT SUM(amount) FROM $TABLE_TRANSACTIONS WHERE transfer_target_account_id = ?", arrayOf(accountId))
            var incomingTransfers = 0.0
            inTransferCursor.use {
                if (it.moveToFirst()) {
                    incomingTransfers = it.getDouble(0)
                }
            }

            // Formula: Current Balance = Initial Balance + Total Income - Total Expenses + Incoming Transfers - Outgoing Transfers
            val currentBalance = initialBalance + totalIncome - totalExpense + incomingTransfers - outgoingTransfers

            val cv = ContentValues().apply {
                put("balance", currentBalance)
                put("updated_at", System.currentTimeMillis())
            }
            db.update(TABLE_ACCOUNTS, cv, "id = ?", arrayOf(accountId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun cursorToTransaction(cursor: Cursor): TransactionItem {
        return TransactionItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            accountId = cursor.getString(cursor.getColumnIndexOrThrow("account_id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
            isIncome = cursor.getInt(cursor.getColumnIndexOrThrow("is_income")) == 1,
            category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            notes = cursor.getString(cursor.getColumnIndexOrThrow("notes")),
            transferTargetAccountId = cursor.getString(cursor.getColumnIndexOrThrow("transfer_target_account_id"))
        )
    }

    // 3. Notes
    fun insertNote(note: NoteItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", note.id)
            put("title", note.title)
            put("content", note.content)
            put("category", note.category)
            put("is_pinned", if (note.isPinned) 1 else 0)
            put("show_on_dashboard", if (note.showOnDashboard) 1 else 0)
            put("color", note.color)
            put("timestamp", note.timestamp)
            put("updated_at", note.updatedAt)
        }
        return db.insertWithOnConflict(TABLE_NOTES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllNotes(): List<NoteItem> {
        val list = mutableListOf<NoteItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_NOTES, null, null, null, null, null, "is_pinned DESC, timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToNote(it))
            }
        }
        return list
    }

    fun getPinnedDashboardNotes(): List<NoteItem> {
        val list = mutableListOf<NoteItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_NOTES, null, "is_pinned = 1", null, null, null, "updated_at DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToNote(it))
            }
        }
        return list
    }

    fun updateNote(note: NoteItem): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("title", note.title)
            put("content", note.content)
            put("category", note.category)
            put("is_pinned", if (note.isPinned) 1 else 0)
            put("show_on_dashboard", if (note.showOnDashboard) 1 else 0)
            put("color", note.color)
            put("updated_at", note.updatedAt)
        }
        return db.update(TABLE_NOTES, cv, "id = ?", arrayOf(note.id))
    }

    fun deleteNote(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_NOTES, "id = ?", arrayOf(id))
    }

    private fun cursorToNote(cursor: Cursor): NoteItem {
        val showOnDashboardIdx = cursor.getColumnIndex("show_on_dashboard")
        val showOnDashboard = if (showOnDashboardIdx != -1) cursor.getInt(showOnDashboardIdx) == 1 else false
        return NoteItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            content = cursor.getString(cursor.getColumnIndexOrThrow("content")),
            category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
            isPinned = cursor.getInt(cursor.getColumnIndexOrThrow("is_pinned")) == 1,
            showOnDashboard = showOnDashboard,
            color = cursor.getString(cursor.getColumnIndexOrThrow("color")) ?: "#087BFF",
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
        )
    }

    // 4. Reminders
    fun insertReminder(reminder: ReminderItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", reminder.id)
            put("title", reminder.title)
            put("description", reminder.description)
            put("due_time", reminder.dueTime)
            put("is_completed", if (reminder.isCompleted) 1 else 0)
            put("priority", reminder.priority)
            put("recurring_type", reminder.recurringType)
            put("timestamp", reminder.timestamp)
        }
        return db.insertWithOnConflict(TABLE_REMINDERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllReminders(): List<ReminderItem> {
        val list = mutableListOf<ReminderItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_REMINDERS, null, null, null, null, null, "due_time ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToReminder(it))
            }
        }
        return list
    }

    fun updateReminder(reminder: ReminderItem): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("title", reminder.title)
            put("description", reminder.description)
            put("due_time", reminder.dueTime)
            put("is_completed", if (reminder.isCompleted) 1 else 0)
            put("priority", reminder.priority)
            put("recurring_type", reminder.recurringType)
        }
        return db.update(TABLE_REMINDERS, cv, "id = ?", arrayOf(reminder.id))
    }

    fun deleteReminder(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_REMINDERS, "id = ?", arrayOf(id))
    }

    private fun cursorToReminder(cursor: Cursor): ReminderItem {
        return ReminderItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
            dueTime = cursor.getLong(cursor.getColumnIndexOrThrow("due_time")),
            isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("is_completed")) == 1,
            priority = cursor.getString(cursor.getColumnIndexOrThrow("priority")) ?: "MEDIUM",
            recurringType = cursor.getString(cursor.getColumnIndexOrThrow("recurring_type")) ?: "NONE",
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp"))
        )
    }

    // 5. Calendar Events
    fun insertCalendarEvent(event: CalendarEventItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", event.id)
            put("title", event.title)
            put("description", event.description)
            put("location", event.location)
            put("start_time", event.startTime)
            put("end_time", event.endTime)
            put("is_all_day", if (event.isAllDay) 1 else 0)
            put("category", event.category)
            put("notification_time", event.notificationTime)
            put("color", event.color)
            put("timestamp", event.timestamp)
            put("is_pinned", if (event.isPinned) 1 else 0)
            put("recurrence_type", event.recurrenceType)
        }
        return db.insertWithOnConflict(TABLE_CALENDAR, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun updateCalendarEvent(event: CalendarEventItem): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("title", event.title)
            put("description", event.description)
            put("location", event.location)
            put("start_time", event.startTime)
            put("end_time", event.endTime)
            put("is_all_day", if (event.isAllDay) 1 else 0)
            put("category", event.category)
            put("notification_time", event.notificationTime)
            put("color", event.color)
            put("is_pinned", if (event.isPinned) 1 else 0)
            put("recurrence_type", event.recurrenceType)
        }
        return db.update(TABLE_CALENDAR, cv, "id = ?", arrayOf(event.id))
    }

    fun getAllCalendarEvents(): List<CalendarEventItem> {
        val list = mutableListOf<CalendarEventItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CALENDAR, null, null, null, null, null, "start_time ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToCalendarEvent(it))
            }
        }
        return list
    }

    fun getPinnedCalendarEvents(): List<CalendarEventItem> {
        val list = mutableListOf<CalendarEventItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CALENDAR, null, "is_pinned = 1", null, null, null, "start_time ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToCalendarEvent(it))
            }
        }
        return list
    }

    fun deleteCalendarEvent(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_CALENDAR, "id = ?", arrayOf(id))
    }

    private fun cursorToCalendarEvent(cursor: Cursor): CalendarEventItem {
        val isPinnedVal = try { cursor.getInt(cursor.getColumnIndexOrThrow("is_pinned")) == 1 } catch (e: Exception) { false }
        val recurrenceType = try { cursor.getString(cursor.getColumnIndexOrThrow("recurrence_type")) ?: "NONE" } catch (e: Exception) { "NONE" }
        return CalendarEventItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
            location = cursor.getString(cursor.getColumnIndexOrThrow("location")),
            startTime = cursor.getLong(cursor.getColumnIndexOrThrow("start_time")),
            endTime = cursor.getLong(cursor.getColumnIndexOrThrow("end_time")),
            isAllDay = cursor.getInt(cursor.getColumnIndexOrThrow("is_all_day")) == 1,
            category = cursor.getString(cursor.getColumnIndexOrThrow("category")) ?: "Work",
            notificationTime = if (cursor.isNull(cursor.getColumnIndexOrThrow("notification_time"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("notification_time")),
            color = cursor.getString(cursor.getColumnIndexOrThrow("color")) ?: "#087BFF",
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            isPinned = isPinnedVal,
            recurrenceType = recurrenceType
        )
    }

    // 6. Journal Entries
    fun insertJournalEntry(entry: JournalEntryItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", entry.id)
            put("title", entry.title)
            put("content", entry.content)
            put("mood", entry.mood)
            put("weather", entry.weather)
            put("location", entry.location)
            put("category", entry.category ?: "Personal")
            put("timestamp", entry.timestamp)
            put("updated_at", entry.updatedAt)
            put("is_pinned", if (entry.isPinned) 1 else 0)
            put("show_on_dashboard", if (entry.showOnDashboard) 1 else 0)
            put("background_style", entry.backgroundStyle ?: "Classic Notebook")
        }
        return db.insertWithOnConflict(TABLE_JOURNAL, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllJournalEntries(): List<JournalEntryItem> {
        val list = mutableListOf<JournalEntryItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_JOURNAL, null, null, null, null, null, "timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToJournalEntry(it))
            }
        }
        return list
    }

    fun getPinnedJournalEntries(): List<JournalEntryItem> {
        val list = mutableListOf<JournalEntryItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_JOURNAL, null, "is_pinned = 1 AND show_on_dashboard = 1", null, null, null, "timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToJournalEntry(it))
            }
        }
        return list
    }

    fun getRecentJournalEntries(limit: Int = 3): List<JournalEntryItem> {
        val list = mutableListOf<JournalEntryItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_JOURNAL, null, "is_pinned = 1 AND show_on_dashboard = 1", null, null, null, "timestamp DESC", limit.toString())
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToJournalEntry(it))
            }
        }
        return list
    }

    fun deleteJournalEntry(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_JOURNAL, "id = ?", arrayOf(id))
    }

    private fun cursorToJournalEntry(cursor: Cursor): JournalEntryItem {
        val isPinnedVal = try { cursor.getInt(cursor.getColumnIndexOrThrow("is_pinned")) == 1 } catch (e: Exception) { false }
        val showOnDashboardVal = try { cursor.getInt(cursor.getColumnIndexOrThrow("show_on_dashboard")) == 1 } catch (e: Exception) { false }
        val bgStyle = try { cursor.getString(cursor.getColumnIndexOrThrow("background_style")) ?: "Classic Notebook" } catch (e: Exception) { "Classic Notebook" }
        return JournalEntryItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            content = cursor.getString(cursor.getColumnIndexOrThrow("content")),
            mood = cursor.getString(cursor.getColumnIndexOrThrow("mood")),
            weather = cursor.getString(cursor.getColumnIndexOrThrow("weather")),
            location = cursor.getString(cursor.getColumnIndexOrThrow("location")),
            category = try { cursor.getString(cursor.getColumnIndexOrThrow("category")) ?: "Personal" } catch (e: Exception) { "Personal" },
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
            isPinned = isPinnedVal,
            showOnDashboard = showOnDashboardVal,
            backgroundStyle = bgStyle
        )
    }

    // 7b. Scrapbook Objects
    fun insertScrapbookObject(obj: ScrapbookObjectItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", obj.id)
            put("journal_id", obj.journalId)
            put("type", obj.type)
            put("content", obj.content)
            put("pos_x", obj.posX)
            put("pos_y", obj.posY)
            put("width", obj.width)
            put("height", obj.height)
            put("rotation", obj.rotation)
            put("layer_order", obj.layerOrder)
            put("text_style", obj.textStyle)
            put("page_number", obj.pageNumber)
        }
        return db.insertWithOnConflict(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun saveScrapbookObjectsForJournal(journalId: String, objects: List<ScrapbookObjectItem>) {
        val db = writableDatabase
        ensureScrapbookObjectsTable(db)
        db.beginTransaction()
        try {
            db.delete(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, "journal_id = ?", arrayOf(journalId))
            try { db.delete(TABLE_JOURNAL_PHOTOS, "journal_id = ?", arrayOf(journalId)) } catch (e: Exception) {}

            for (obj in objects) {
                val cv = ContentValues().apply {
                    put("id", if (obj.id.isNotBlank()) obj.id else java.util.UUID.randomUUID().toString())
                    put("journal_id", journalId)
                    put("type", obj.type)
                    put("content", obj.content)
                    put("pos_x", obj.posX)
                    put("pos_y", obj.posY)
                    put("width", obj.width)
                    put("height", obj.height)
                    put("rotation", obj.rotation)
                    put("layer_order", obj.layerOrder)
                    put("text_style", obj.textStyle ?: "#14213D")
                    put("page_number", obj.pageNumber.coerceAtLeast(1))
                }
                db.insertWithOnConflict(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)

                if (obj.type.equals("PHOTO", ignoreCase = true)) {
                    val pCv = ContentValues().apply {
                        put("id", if (obj.id.isNotBlank()) obj.id else java.util.UUID.randomUUID().toString())
                        put("journal_id", journalId)
                        put("photo_uri", obj.content)
                        put("caption", "Vintage Stamp")
                        put("timestamp", System.currentTimeMillis())
                        put("pos_x", obj.posX)
                        put("pos_y", obj.posY)
                        put("width", obj.width)
                        put("height", obj.height)
                        put("rotation", obj.rotation)
                        put("layer_order", obj.layerOrder)
                    }
                    try {
                        db.insertWithOnConflict(TABLE_JOURNAL_PHOTOS, null, pCv, SQLiteDatabase.CONFLICT_REPLACE)
                    } catch (e: Exception) {}
                }
            }
            db.setTransactionSuccessful()
            android.util.Log.d("StarlightDB", "Saved ${objects.size} scrapbook objects for journal $journalId")
        } catch (e: Exception) {
            android.util.Log.e("StarlightDB", "Failed to save scrapbook objects", e)
        } finally {
            db.endTransaction()
        }
    }

    fun getScrapbookObjectsForJournal(journalId: String): List<ScrapbookObjectItem> {
        val list = mutableListOf<ScrapbookObjectItem>()
        val db = readableDatabase
        ensureScrapbookObjectsTable(db)
        try {
            val cursor = db.query(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, null, "journal_id = ?", arrayOf(journalId), null, null, "page_number ASC, layer_order ASC")
            cursor.use {
                while (it.moveToNext()) {
                    list.add(cursorToScrapbookObject(it))
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("StarlightDB", "Failed to query scrapbook objects", e)
        }
        android.util.Log.d("StarlightDB", "Retrieved ${list.size} scrapbook objects for journal $journalId")
        if (list.isEmpty()) {
            val photos = getPhotosForJournal(journalId)
            return photos.map { p ->
                ScrapbookObjectItem(
                    id = p.id,
                    journalId = p.journalId,
                    type = "PHOTO",
                    content = p.photoUri,
                    posX = p.posX,
                    posY = p.posY,
                    width = p.width,
                    height = p.height,
                    rotation = p.rotation,
                    layerOrder = p.layerOrder,
                    pageNumber = 1
                )
            }
        }
        return list
    }

    fun deleteScrapbookObject(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, "id = ?", arrayOf(id))
    }

    fun deleteScrapbookObjectsForJournal(journalId: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, "journal_id = ?", arrayOf(journalId))
    }

    private fun cursorToScrapbookObject(cursor: Cursor): ScrapbookObjectItem {
        fun getStr(name: String, default: String = ""): String {
            val idx = cursor.getColumnIndex(name)
            return if (idx != -1 && !cursor.isNull(idx)) cursor.getString(idx) else default
        }
        fun getFloat(name: String, default: Float = 0f): Float {
            val idx = cursor.getColumnIndex(name)
            return if (idx != -1 && !cursor.isNull(idx)) cursor.getFloat(idx) else default
        }
        fun getInt(name: String, default: Int = 0): Int {
            val idx = cursor.getColumnIndex(name)
            return if (idx != -1 && !cursor.isNull(idx)) cursor.getInt(idx) else default
        }

        return ScrapbookObjectItem(
            id = getStr("id", java.util.UUID.randomUUID().toString()),
            journalId = getStr("journal_id"),
            type = getStr("type", "TEXT"),
            content = getStr("content"),
            posX = getFloat("pos_x", 20f),
            posY = getFloat("pos_y", 20f),
            width = getFloat("width", 170f),
            height = getFloat("height", 180f),
            rotation = getFloat("rotation", 0f),
            layerOrder = getInt("layer_order", 0),
            textStyle = getStr("text_style", "#14213D"),
            pageNumber = getInt("page_number", 1).coerceAtLeast(1)
        )
    }

    fun getActiveUpcomingReminders(limit: Int = 3): List<ReminderItem> {
        val list = mutableListOf<ReminderItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_REMINDERS, null, "is_completed = 0", null, null, null, "due_time ASC", limit.toString())
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToReminder(it))
            }
        }
        return list
    }

    // 7. Journal Photos (with ON DELETE CASCADE)
    fun insertJournalPhoto(photo: JournalPhotoItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", photo.id)
            put("journal_id", photo.journalId)
            put("photo_uri", photo.photoUri)
            put("caption", photo.caption)
            put("timestamp", photo.timestamp)
            put("pos_x", photo.posX)
            put("pos_y", photo.posY)
            put("width", photo.width)
            put("height", photo.height)
            put("rotation", photo.rotation)
            put("layer_order", photo.layerOrder)
        }
        return db.insertWithOnConflict(TABLE_JOURNAL_PHOTOS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getPhotosForJournal(journalId: String): List<JournalPhotoItem> {
        val list = mutableListOf<JournalPhotoItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_JOURNAL_PHOTOS, null, "journal_id = ?", arrayOf(journalId), null, null, "layer_order ASC, timestamp ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToJournalPhoto(it))
            }
        }
        return list
    }

    fun deleteJournalPhoto(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_JOURNAL_PHOTOS, "id = ?", arrayOf(id))
    }

    private fun cursorToJournalPhoto(cursor: Cursor): JournalPhotoItem {
        val posX = try { cursor.getFloat(cursor.getColumnIndexOrThrow("pos_x")) } catch (e: Exception) { 20f }
        val posY = try { cursor.getFloat(cursor.getColumnIndexOrThrow("pos_y")) } catch (e: Exception) { 20f }
        val width = try { cursor.getFloat(cursor.getColumnIndexOrThrow("width")) } catch (e: Exception) { 170f }
        val height = try { cursor.getFloat(cursor.getColumnIndexOrThrow("height")) } catch (e: Exception) { 180f }
        val rotation = try { cursor.getFloat(cursor.getColumnIndexOrThrow("rotation")) } catch (e: Exception) { 0f }
        val layerOrder = try { cursor.getInt(cursor.getColumnIndexOrThrow("layer_order")) } catch (e: Exception) { 0 }

        return JournalPhotoItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            journalId = cursor.getString(cursor.getColumnIndexOrThrow("journal_id")),
            photoUri = cursor.getString(cursor.getColumnIndexOrThrow("photo_uri")),
            caption = cursor.getString(cursor.getColumnIndexOrThrow("caption")),
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            posX = posX,
            posY = posY,
            width = width,
            height = height,
            rotation = rotation,
            layerOrder = layerOrder
        )
    }

    // 8. Alarms
    fun insertAlarm(alarm: AlarmItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", alarm.id)
            put("time", alarm.time)
            put("hour", alarm.hour)
            put("minute", alarm.minute)
            put("label", alarm.label)
            put("is_enabled", if (alarm.isEnabled) 1 else 0)
            put("days_of_week", alarm.daysOfWeek)
            put("ringtone_uri", alarm.ringtoneUri)
            put("vibrate", if (alarm.vibrate) 1 else 0)
        }
        return db.insertWithOnConflict(TABLE_ALARMS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllAlarms(): List<AlarmItem> {
        val list = mutableListOf<AlarmItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_ALARMS, null, null, null, null, null, "hour ASC, minute ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToAlarm(it))
            }
        }
        return list
    }

    fun updateAlarm(alarm: AlarmItem): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("time", alarm.time)
            put("hour", alarm.hour)
            put("minute", alarm.minute)
            put("label", alarm.label)
            put("is_enabled", if (alarm.isEnabled) 1 else 0)
            put("days_of_week", alarm.daysOfWeek)
            put("ringtone_uri", alarm.ringtoneUri)
            put("vibrate", if (alarm.vibrate) 1 else 0)
        }
        return db.update(TABLE_ALARMS, cv, "id = ?", arrayOf(alarm.id))
    }

    fun deleteAlarm(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_ALARMS, "id = ?", arrayOf(id))
    }

    private fun cursorToAlarm(cursor: Cursor): AlarmItem {
        return AlarmItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            time = cursor.getString(cursor.getColumnIndexOrThrow("time")),
            hour = cursor.getInt(cursor.getColumnIndexOrThrow("hour")),
            minute = cursor.getInt(cursor.getColumnIndexOrThrow("minute")),
            label = cursor.getString(cursor.getColumnIndexOrThrow("label")),
            isEnabled = cursor.getInt(cursor.getColumnIndexOrThrow("is_enabled")) == 1,
            daysOfWeek = cursor.getString(cursor.getColumnIndexOrThrow("days_of_week")),
            ringtoneUri = cursor.getString(cursor.getColumnIndexOrThrow("ringtone_uri")),
            vibrate = cursor.getInt(cursor.getColumnIndexOrThrow("vibrate")) == 1
        )
    }

    // 9. Timers
    fun insertTimer(timer: TimerItem): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", timer.id)
            put("timer_name", timer.timerName)
            put("hours", timer.hours)
            put("minutes", timer.minutes)
            put("seconds", timer.seconds)
            put("sound_type", timer.soundType)
            put("vibration_enabled", if (timer.vibrationEnabled) 1 else 0)
            put("created_at", timer.createdAt)
            put("updated_at", timer.updatedAt)
        }
        return db.insertWithOnConflict(TABLE_TIMERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllTimers(): List<TimerItem> {
        val list = mutableListOf<TimerItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_TIMERS, null, null, null, null, null, "created_at DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToTimer(it))
            }
        }
        return list
    }

    fun updateTimer(timer: TimerItem): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("timer_name", timer.timerName)
            put("hours", timer.hours)
            put("minutes", timer.minutes)
            put("seconds", timer.seconds)
            put("sound_type", timer.soundType)
            put("vibration_enabled", if (timer.vibrationEnabled) 1 else 0)
            put("updated_at", timer.updatedAt)
        }
        return db.update(TABLE_TIMERS, cv, "id = ?", arrayOf(timer.id))
    }

    fun deleteTimer(id: String): Int {
        val db = writableDatabase
        return db.delete(TABLE_TIMERS, "id = ?", arrayOf(id))
    }

    private fun cursorToTimer(cursor: Cursor): TimerItem {
        return TimerItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            timerName = cursor.getString(cursor.getColumnIndexOrThrow("timer_name")),
            hours = cursor.getInt(cursor.getColumnIndexOrThrow("hours")),
            minutes = cursor.getInt(cursor.getColumnIndexOrThrow("minutes")),
            seconds = cursor.getInt(cursor.getColumnIndexOrThrow("seconds")),
            soundType = cursor.getString(cursor.getColumnIndexOrThrow("sound_type")) ?: "Default",
            vibrationEnabled = cursor.getInt(cursor.getColumnIndexOrThrow("vibration_enabled")) == 1,
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
        )
    }

    // 10. Notification History
    fun insertNotificationHistory(item: NotificationHistoryItem): Long {
        val db = writableDatabase
        ensureNotificationHistoryTable(db)
        val cv = ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("message", item.message)
            put("category", item.category)
            put("timestamp", item.timestamp)
            put("is_read", if (item.isRead) 1 else 0)
            put("target_route", item.targetRoute)
        }
        return db.insertWithOnConflict(TABLE_NOTIFICATION_HISTORY, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllNotificationHistory(): List<NotificationHistoryItem> {
        val list = mutableListOf<NotificationHistoryItem>()
        val db = readableDatabase
        ensureNotificationHistoryTable(db)
        try {
            val cursor = db.query(TABLE_NOTIFICATION_HISTORY, null, null, null, null, null, "timestamp DESC")
            cursor.use {
                while (it.moveToNext()) {
                    list.add(cursorToNotificationHistory(it))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun getUnreadNotificationCount(): Int {
        val db = readableDatabase
        ensureNotificationHistoryTable(db)
        try {
            val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_NOTIFICATION_HISTORY WHERE is_read = 0", null)
            cursor.use {
                if (it.moveToFirst()) return it.getInt(0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return 0
    }

    fun markNotificationAsRead(id: String): Int {
        val db = writableDatabase
        ensureNotificationHistoryTable(db)
        val cv = ContentValues().apply { put("is_read", 1) }
        return db.update(TABLE_NOTIFICATION_HISTORY, cv, "id = ?", arrayOf(id))
    }

    fun markAllNotificationsAsRead(): Int {
        val db = writableDatabase
        ensureNotificationHistoryTable(db)
        val cv = ContentValues().apply { put("is_read", 1) }
        return db.update(TABLE_NOTIFICATION_HISTORY, cv, "is_read = 0", null)
    }

    fun deleteNotificationHistory(id: String): Int {
        val db = writableDatabase
        ensureNotificationHistoryTable(db)
        return db.delete(TABLE_NOTIFICATION_HISTORY, "id = ?", arrayOf(id))
    }

    fun clearAllNotificationHistory(): Int {
        val db = writableDatabase
        ensureNotificationHistoryTable(db)
        return db.delete(TABLE_NOTIFICATION_HISTORY, null, null)
    }

    private fun cursorToNotificationHistory(cursor: Cursor): NotificationHistoryItem {
        return NotificationHistoryItem(
            id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            message = cursor.getString(cursor.getColumnIndexOrThrow("message")),
            category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
            timestamp = cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
            isRead = cursor.getInt(cursor.getColumnIndexOrThrow("is_read")) == 1,
            targetRoute = try { cursor.getString(cursor.getColumnIndexOrThrow("target_route")) } catch (e: Exception) { null }
        )
    }

    // --- Seeding Sample Data & Fresh Clean Reset ---

    fun seedSampleDataIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences("starlight_db_init", Context.MODE_PRIVATE)
        val isCleaned = prefs.getBoolean("db_cleaned_v1", false)
        if (!isCleaned) {
            clearAllData()
            prefs.edit().putBoolean("db_cleaned_v1", true).apply()
            android.util.Log.d("StarlightDB", "Database wiped clean to zero for fresh app installation")
        }
    }

    fun clearAllData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_TRANSACTIONS, null, null)
            db.delete(TABLE_ACCOUNTS, null, null)
            db.delete(TABLE_NOTES, null, null)
            db.delete(TABLE_REMINDERS, null, null)
            db.delete(TABLE_CALENDAR, null, null)
            db.delete(TABLE_JOURNAL_SCRAPBOOK_OBJECTS, null, null)
            db.delete(TABLE_JOURNAL_PHOTOS, null, null)
            db.delete(TABLE_JOURNAL, null, null)
            db.delete(TABLE_ALARMS, null, null)
            db.delete(TABLE_TIMERS, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // --- Local Backup & Restore ---

    fun backupDatabase(context: Context, backupFile: File): Boolean {
        return try {
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            if (!dbFile.exists()) return false
            close()
            FileInputStream(dbFile).use { input ->
                FileOutputStream(backupFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun restoreDatabase(context: Context, backupFile: File): Boolean {
        return try {
            if (!backupFile.exists()) return false
            close()
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            FileInputStream(backupFile).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun exportTransactionsToCsv(csvFile: File): Boolean {
        return try {
            val transactions = getAllTransactions()
            csvFile.printWriter().use { out ->
                out.println("ID,AccountID,Title,Amount,IsIncome,Category,Timestamp,Notes,TransferTargetAccountId")
                for (tx in transactions) {
                    out.println("${tx.id},${tx.accountId},\"${tx.title}\",${tx.amount},${tx.isIncome},\"${tx.category ?: ""}\",${tx.timestamp},\"${tx.notes ?: ""}\",${tx.transferTargetAccountId ?: ""}")
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
