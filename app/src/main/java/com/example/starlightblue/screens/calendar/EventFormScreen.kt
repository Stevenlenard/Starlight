package com.example.starlightblue.screens.calendar

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.starlightblue.models.CalendarEventItem
import com.example.starlightblue.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFormScreen(
    eventToEdit: CalendarEventItem? = null,
    onSave: (CalendarEventItem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(eventToEdit?.title ?: "") }
    var description by remember { mutableStateOf(eventToEdit?.description ?: "") }
    var location by remember { mutableStateOf(eventToEdit?.location ?: "") }
    var category by remember { mutableStateOf(eventToEdit?.category ?: "Work") }

    // Start-of-day timestamp for event date
    var eventDateMillis by remember {
        val initialTime = eventToEdit?.startTime ?: System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = initialTime
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        mutableStateOf(cal.timeInMillis)
    }

    var notificationOption by remember {
        mutableStateOf(
            when {
                eventToEdit?.notificationTime == null -> "None"
                eventToEdit.notificationTime == eventToEdit.startTime -> "On event date"
                eventToEdit.notificationTime == eventToEdit.startTime - 86400000L -> "1 day before"
                else -> "On event date"
            }
        )
    }

    var recurrenceOption by remember {
        mutableStateOf(
            when (eventToEdit?.recurrenceType) {
                "DAILY" -> "Daily"
                "WEEKLY" -> "Weekly"
                "MONTHLY" -> "Monthly"
                "YEARLY" -> "Yearly"
                else -> "Does not repeat"
            }
        )
    }

    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()) }
    var expandedCategory by remember { mutableStateOf(false) }
    var expandedNotification by remember { mutableStateOf(false) }
    var expandedRecurrence by remember { mutableStateOf(false) }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = eventDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                eventDateMillis = selectedCal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (eventToEdit == null) "New Calendar Event" else "Edit Event", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (title.isBlank()) return@TextButton
                            val notifTime = when (notificationOption) {
                                "On event date" -> eventDateMillis
                                "1 day before" -> eventDateMillis - 86400000L
                                else -> null
                            }
                            val recType = when (recurrenceOption) {
                                "Daily" -> "DAILY"
                                "Weekly" -> "WEEKLY"
                                "Monthly" -> "MONTHLY"
                                "Yearly" -> "YEARLY"
                                else -> "NONE"
                            }
                            val startOfDay = eventDateMillis
                            val endOfDay = startOfDay + 86399999L

                            val event = CalendarEventItem(
                                id = eventToEdit?.id ?: "cal_${System.currentTimeMillis()}",
                                title = title.trim(),
                                description = description.ifBlank { null },
                                location = location.ifBlank { null },
                                startTime = startOfDay,
                                endTime = endOfDay,
                                isAllDay = true,
                                category = category,
                                notificationTime = notifTime,
                                color = when (category) {
                                    "Work" -> "#087BFF"
                                    "Personal" -> "#10B981"
                                    "Meeting" -> "#8B5CF6"
                                    "Holiday" -> "#F59E0B"
                                    "Family" -> "#EC4899"
                                    else -> "#087BFF"
                                },
                                timestamp = eventToEdit?.timestamp ?: System.currentTimeMillis(),
                                isPinned = eventToEdit?.isPinned ?: false,
                                recurrenceType = recType
                            )
                            onSave(event)
                        },
                        enabled = title.isNotBlank()
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = AppColors.ElectricBlue)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Event Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event Title *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            // Category Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedCategory,
                onExpandedChange = { expandedCategory = !expandedCategory }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(
                    expanded = expandedCategory,
                    onDismissRequest = { expandedCategory = false }
                ) {
                    listOf("Work", "Personal", "Meeting", "Holiday", "Family", "Health").forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                expandedCategory = false
                            }
                        )
                    }
                }
            }

            // Event Date Picker Card (Start/End Time completely removed!)
            OutlinedCard(
                onClick = { showDatePicker() },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = AppColors.ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Event Date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Text(dateFormat.format(Date(eventDateMillis)), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = "Change Date", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }

            // Recurrence Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedRecurrence,
                onExpandedChange = { expandedRecurrence = !expandedRecurrence }
            ) {
                OutlinedTextField(
                    value = recurrenceOption,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Repeat / Recurrence") },
                    leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRecurrence) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(
                    expanded = expandedRecurrence,
                    onDismissRequest = { expandedRecurrence = false }
                ) {
                    listOf("Does not repeat", "Daily", "Weekly", "Monthly", "Yearly").forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                recurrenceOption = opt
                                expandedRecurrence = false
                            }
                        )
                    }
                }
            }

            // Location Input
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location (Optional)") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            // Notification Reminder Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedNotification,
                onExpandedChange = { expandedNotification = !expandedNotification }
            ) {
                OutlinedTextField(
                    value = notificationOption,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Notification Reminder") },
                    leadingIcon = { Icon(Icons.Rounded.Notifications, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedNotification) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(
                    expanded = expandedNotification,
                    onDismissRequest = { expandedNotification = false }
                ) {
                    listOf("None", "On event date", "1 day before").forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt) },
                            onClick = {
                                notificationOption = opt
                                expandedNotification = false
                            }
                        )
                    }
                }
            }

            // Description / Notes
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Notes (Optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = MaterialTheme.shapes.medium
            )
        }
    }
}
