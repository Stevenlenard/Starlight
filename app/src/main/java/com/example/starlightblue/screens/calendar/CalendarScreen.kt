package com.example.starlightblue.screens.calendar

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.ConfigurationCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.CalendarEventItem
import com.example.starlightblue.models.ReminderItem
import com.example.starlightblue.services.NotificationService
import com.example.starlightblue.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

fun isSameDayOrAfter(dayCal: Calendar, eventCal: Calendar): Boolean {
    val dayTrunc = (dayCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val eventTrunc = (eventCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return dayTrunc.timeInMillis >= eventTrunc.timeInMillis
}

/**
 * Calculates whether a calendar event occurs on a specific day, handling YEARLY, MONTHLY, WEEKLY, DAILY, and NONE.
 */
fun isEventOccurringOnDay(event: CalendarEventItem, dayCal: Calendar): Boolean {
    val eventCal = Calendar.getInstance().apply { timeInMillis = event.startTime }
    if (!isSameDayOrAfter(dayCal, eventCal)) return false

    val recType = (event.recurrenceType ?: "NONE").uppercase()
    return when (recType) {
        "DAILY" -> true
        "WEEKLY" -> dayCal.get(Calendar.DAY_OF_WEEK) == eventCal.get(Calendar.DAY_OF_WEEK)
        "MONTHLY" -> {
            val targetDay = eventCal.get(Calendar.DAY_OF_MONTH)
            val maxDaysInMonth = dayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val expectedDay = targetDay.coerceAtMost(maxDaysInMonth)
            dayCal.get(Calendar.DAY_OF_MONTH) == expectedDay
        }
        "YEARLY" -> {
            val isSameMonth = dayCal.get(Calendar.MONTH) == eventCal.get(Calendar.MONTH)
            if (!isSameMonth) {
                false
            } else {
                val targetDay = eventCal.get(Calendar.DAY_OF_MONTH)
                val maxDaysInMonth = dayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val expectedDay = targetDay.coerceAtMost(maxDaysInMonth)
                dayCal.get(Calendar.DAY_OF_MONTH) == expectedDay
            }
        }
        else -> isSameDay(dayCal, eventCal)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(initialSubScreen: String = "main") {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val notificationService = remember { NotificationService(context) }

    var events by remember { mutableStateOf(listOf<CalendarEventItem>()) }
    var reminders by remember { mutableStateOf(listOf<ReminderItem>()) }

    var currentSubScreen by remember { mutableStateOf(initialSubScreen) } // "main", "add", "edit"
    var eventToEdit by remember { mutableStateOf<CalendarEventItem?>(null) }

    var viewMode by remember { mutableStateOf("Monthly") } // "Monthly", "Weekly", "Daily"
    var selectedCalendarDate by remember { mutableStateOf(Calendar.getInstance()) }

    fun loadData() {
        events = dbHelper.getAllCalendarEvents()
        reminders = dbHelper.getAllReminders()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadData()
    }

    when (currentSubScreen) {
        "add" -> {
            EventFormScreen(
                onSave = { newEvent ->
                    dbHelper.insertCalendarEvent(newEvent)
                    if (newEvent.notificationTime != null) {
                        notificationService.scheduleCalendarEvent(newEvent)
                    }
                    loadData()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Event added successfully", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "main" }
            )
            return
        }
        "edit" -> {
            EventFormScreen(
                eventToEdit = eventToEdit,
                onSave = { updated ->
                    dbHelper.updateCalendarEvent(updated)
                    if (updated.notificationTime != null) {
                        notificationService.scheduleCalendarEvent(updated)
                    }
                    loadData()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Event updated successfully", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "main" }
            )
            return
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendar & Schedule", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { loadData() }) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { currentSubScreen = "add" },
                containerColor = AppColors.ElectricBlue,
                contentColor = Color.White
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Event")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // View Mode Selector Tabs
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Monthly", "Weekly", "Daily").forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3)
                    ) {
                        Text(mode, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Navigation Header (Month/Week/Day + Arrows + Today)
            CalendarNavigationHeader(
                viewMode = viewMode,
                selectedDate = selectedCalendarDate,
                onDateChanged = { selectedCalendarDate = it }
            )

            // View Content
            when (viewMode) {
                "Monthly" -> {
                    MonthlyCalendarView(
                        selectedDate = selectedCalendarDate,
                        events = events,
                        reminders = reminders,
                        onDateSelected = { newDate ->
                            selectedCalendarDate = newDate
                            viewMode = "Daily"
                        }
                    )
                }
                "Weekly" -> {
                    WeeklyCalendarView(
                        selectedDate = selectedCalendarDate,
                        events = events,
                        reminders = reminders,
                        onEditEvent = { ev ->
                            eventToEdit = ev
                            currentSubScreen = "edit"
                        },
                        onDeleteEvent = { ev ->
                            dbHelper.deleteCalendarEvent(ev.id)
                            loadData()
                            Toast.makeText(context, "Event deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                "Daily" -> {
                    DailyScheduleView(
                        selectedDate = selectedCalendarDate,
                        events = events,
                        reminders = reminders,
                        onEditEvent = { ev ->
                            eventToEdit = ev
                            currentSubScreen = "edit"
                        },
                        onDeleteEvent = { ev ->
                            dbHelper.deleteCalendarEvent(ev.id)
                            loadData()
                            Toast.makeText(context, "Event deleted", Toast.LENGTH_SHORT).show()
                        },
                        onToggleReminder = { rem ->
                            val updated = rem.copy(isCompleted = !rem.isCompleted)
                            dbHelper.updateReminder(updated)
                            loadData()
                        },
                        onPinToggle = { ev ->
                            val updated = ev.copy(isPinned = !ev.isPinned)
                            dbHelper.updateCalendarEvent(updated)
                            loadData()
                            Toast.makeText(context, if (updated.isPinned) "Pinned to Dashboard" else "Unpinned", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarNavigationHeader(
    viewMode: String,
    selectedDate: Calendar,
    onDateChanged: (Calendar) -> Unit
) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val headerText = remember(viewMode, selectedDate) {
        when (viewMode) {
            "Monthly" -> SimpleDateFormat("MMMM yyyy", locale).format(selectedDate.time)
            "Weekly" -> {
                val startWeek = selectedDate.clone() as Calendar
                startWeek.set(Calendar.DAY_OF_WEEK, startWeek.firstDayOfWeek)
                val endWeek = startWeek.clone() as Calendar
                endWeek.add(Calendar.DAY_OF_MONTH, 6)
                val fmt = SimpleDateFormat("MMM dd", locale)
                "${fmt.format(startWeek.time)} - ${fmt.format(endWeek.time)}, ${selectedDate.get(Calendar.YEAR)}"
            }
            else -> SimpleDateFormat("EEEE, MMM dd, yyyy", locale).format(selectedDate.time)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                val newCal = selectedDate.clone() as Calendar
                when (viewMode) {
                    "Monthly" -> newCal.add(Calendar.MONTH, -1)
                    "Weekly" -> newCal.add(Calendar.WEEK_OF_YEAR, -1)
                    else -> newCal.add(Calendar.DAY_OF_MONTH, -1)
                }
                onDateChanged(newCal)
            }) {
                Icon(imageVector = Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = headerText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.widthIn(min = 160.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = {
                val newCal = selectedDate.clone() as Calendar
                when (viewMode) {
                    "Monthly" -> newCal.add(Calendar.MONTH, 1)
                    "Weekly" -> newCal.add(Calendar.WEEK_OF_YEAR, 1)
                    else -> newCal.add(Calendar.DAY_OF_MONTH, 1)
                }
                onDateChanged(newCal)
            }) {
                Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = "Next", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        OutlinedButton(
            onClick = { onDateChanged(Calendar.getInstance()) },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground)
        ) {
            Text("Today", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MonthlyCalendarView(
    selectedDate: Calendar,
    events: List<CalendarEventItem>,
    reminders: List<ReminderItem>,
    onDateSelected: (Calendar) -> Unit
) {
    val calendar = selectedDate.clone() as Calendar
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1

    val daysList = mutableListOf<Calendar?>()
    repeat(startDayOfWeek) {
        daysList.add(null)
    }
    for (day in 1..maxDays) {
        val dayCal = calendar.clone() as Calendar
        dayCal.set(Calendar.DAY_OF_MONTH, day)
        daysList.add(dayCal)
    }

    val today = Calendar.getInstance()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val weeks = daysList.chunked(7)
        weeks.forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                week.forEach { dayCal ->
                    if (dayCal == null) {
                        Spacer(modifier = Modifier.weight(1f).height(56.dp))
                    } else {
                        val dayCalNonNull = dayCal
                        val isToday = dayCalNonNull.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                                dayCalNonNull.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)

                        val isSelected = dayCalNonNull.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                                dayCalNonNull.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)

                        val dayStart = (dayCalNonNull.clone() as Calendar).apply {
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val dayEnd = dayStart + 86400000L

                        val hasEvents = events.any { isEventOccurringOnDay(it, dayCalNonNull) }
                        val hasReminders = reminders.any { it.dueTime in dayStart..dayEnd }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> Color(0xFF102B5C)
                                        isToday -> Color(0xFF193F80)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDateSelected(dayCalNonNull) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${dayCalNonNull.get(Calendar.DAY_OF_MONTH)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Bold
                                    ),
                                    color = when {
                                        isSelected || isToday -> Color.White
                                        else -> MaterialTheme.colorScheme.onBackground
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (hasEvents) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.ElectricBlue)
                                        )
                                    }
                                    if (hasReminders) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                repeat(7 - week.size) {
                    Spacer(modifier = Modifier.weight(1f).height(56.dp))
                }
            }
        }
    }
}

@Composable
fun WeeklyCalendarView(
    selectedDate: Calendar,
    events: List<CalendarEventItem>,
    reminders: List<ReminderItem>,
    onEditEvent: (CalendarEventItem) -> Unit,
    onDeleteEvent: (CalendarEventItem) -> Unit
) {
    val startWeek = selectedDate.clone() as Calendar
    startWeek.set(Calendar.DAY_OF_WEEK, startWeek.firstDayOfWeek)

    val weekDays = (0..6).map { i ->
        val d = startWeek.clone() as Calendar
        d.add(Calendar.DAY_OF_MONTH, i)
        d
    }

    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val dayFormat = remember { SimpleDateFormat("EEE, MMM dd", locale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(weekDays) { dayCal ->
            val dayStart = (dayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + 86400000L

            val dayEvents = events.filter { isEventOccurringOnDay(it, dayCal) }
            val dayReminders = reminders.filter { it.dueTime in dayStart..dayEnd }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dayFormat.format(dayCal.time),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AppColors.ElectricBlue
                    )
                    HorizontalDivider()

                    if (dayEvents.isEmpty() && dayReminders.isEmpty()) {
                        Text("No events or reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }

                    dayEvents.forEach { event ->
                        EventRowItem(event = event, onEdit = { onEditEvent(event) }, onDelete = { onDeleteEvent(event) })
                    }

                    dayReminders.forEach { reminder ->
                        ReminderRowItem(reminder = reminder)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyScheduleView(
    selectedDate: Calendar,
    events: List<CalendarEventItem>,
    reminders: List<ReminderItem>,
    onEditEvent: (CalendarEventItem) -> Unit,
    onDeleteEvent: (CalendarEventItem) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onPinToggle: (CalendarEventItem) -> Unit
) {
    val dayStart = (selectedDate.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val dayEnd = dayStart + 86400000L

    val dayEvents = events.filter { isEventOccurringOnDay(it, selectedDate) }
    val dayReminders = reminders.filter { it.dueTime in dayStart..dayEnd }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (dayEvents.isEmpty() && dayReminders.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(64.dp), tint = AppColors.ElectricBlue.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No schedule for this day", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }
        }

        if (dayEvents.isNotEmpty()) {
            item {
                Text("Calendar Events", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
            }
            items(dayEvents) { event ->
                EventCardItem(
                    event = event,
                    onEdit = { onEditEvent(event) },
                    onDelete = { onDeleteEvent(event) },
                    onPinToggle = { onPinToggle(event) }
                )
            }
        }

        if (dayReminders.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Reminders & Tasks", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
            }
            items(dayReminders) { reminder ->
                ReminderCardItem(reminder = reminder, onToggle = { onToggleReminder(reminder) })
            }
        }
    }
}

@Composable
fun EventRowItem(event: CalendarEventItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    val recText = when (event.recurrenceType?.uppercase()) {
        "YEARLY" -> " 🔁 Yearly"
        "MONTHLY" -> " 🔁 Monthly"
        "WEEKLY" -> " 🔁 Weekly"
        "DAILY" -> " 🔁 Daily"
        else -> ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(event.title + recText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            if (!event.location.isNullOrBlank()) {
                Text("📍 ${event.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
        IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350))
        }
    }
}

@Composable
fun ReminderRowItem(reminder: ReminderItem) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val timeFormat = remember { SimpleDateFormat("HH:mm", locale) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(reminder.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            Text("Reminder at ${timeFormat.format(Date(reminder.dueTime))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Badge(containerColor = if (reminder.isCompleted) Color(0xFF10B981) else AppColors.ElectricBlue) {
            Text(if (reminder.isCompleted) "Done" else "Pending", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
    }
}

@Composable
fun EventCardItem(event: CalendarEventItem, onEdit: () -> Unit, onDelete: () -> Unit, onPinToggle: () -> Unit) {
    val recLabel = when (event.recurrenceType?.uppercase()) {
        "YEARLY" -> "Yearly"
        "MONTHLY" -> "Monthly"
        "WEEKLY" -> "Weekly"
        "DAILY" -> "Daily"
        else -> null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(containerColor = AppColors.ElectricBlue) {
                        Text(event.category ?: "Work", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    if (recLabel != null) {
                        Badge(containerColor = Color(0xFF8B5CF6)) {
                            Text("🔁 $recLabel", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text(event.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                if (!event.location.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("📍 ${event.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
                val desc = event.description
                if (!desc.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
            Column {
                IconButton(onClick = onPinToggle) {
                    Icon(
                        imageVector = if (event.isPinned) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                        contentDescription = "Pin",
                        tint = if (event.isPinned) AppColors.ElectricBlue else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit", tint = AppColors.ElectricBlue)
                }
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350))
                }
            }
        }
    }
}

@Composable
fun ReminderCardItem(reminder: ReminderItem, onToggle: () -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val timeFormat = remember { SimpleDateFormat("HH:mm", locale) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(containerColor = if (reminder.priority == "HIGH") Color(0xFFEF5350) else AppColors.ElectricBlue) {
                        Text(reminder.priority, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Due: ${timeFormat.format(Date(reminder.dueTime))}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF10B981))
                val desc = reminder.description
                if (!desc.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
            Checkbox(
                checked = reminder.isCompleted,
                onCheckedChange = { onToggle() }
            )
        }
    }
}
