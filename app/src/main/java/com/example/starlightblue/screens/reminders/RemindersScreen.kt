package com.example.starlightblue.screens.reminders

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.ReminderItem
import com.example.starlightblue.services.NotificationService
import com.example.starlightblue.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen() {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val notificationService = remember { NotificationService(context) }

    var reminders by remember { mutableStateOf(listOf<ReminderItem>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Active", "Completed", "High Priority"

    var currentSubScreen by remember { mutableStateOf("main") } // "main", "add", "edit"
    var reminderToEdit by remember { mutableStateOf<ReminderItem?>(null) }

    fun loadReminders() {
        reminders = dbHelper.getAllReminders()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadReminders()
    }

    val filteredReminders = reminders.filter { reminder ->
        val matchesFilter = when (selectedFilter) {
            "Active" -> !reminder.isCompleted
            "Completed" -> reminder.isCompleted
            "High Priority" -> reminder.priority == "HIGH"
            else -> true
        }
        val matchesSearch = searchQuery.isBlank() ||
                reminder.title.contains(searchQuery, ignoreCase = true) ||
                (reminder.description?.contains(searchQuery, ignoreCase = true) == true)
        matchesFilter && matchesSearch
    }

    when (currentSubScreen) {
        "add" -> {
            ReminderFormScreen(
                onSave = { newReminder ->
                    dbHelper.insertReminder(newReminder)
                    notificationService.scheduleReminder(newReminder)
                    loadReminders()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Reminder scheduled successfully", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "main" }
            )
            return
        }
        "edit" -> {
            ReminderFormScreen(
                reminderToEdit = reminderToEdit,
                onSave = { updated ->
                    dbHelper.insertReminder(updated)
                    notificationService.scheduleReminder(updated)
                    loadReminders()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Reminder updated successfully", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "main" }
            )
            return
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reminders & Tasks", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { loadReminders() }) {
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
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Reminder")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search reminders...") },
                leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "Active", "Completed", "High Priority")) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.ElectricBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (filteredReminders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No reminders found", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredReminders, key = { it.id }) { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            onToggleComplete = {
                                val toggled = reminder.copy(isCompleted = !reminder.isCompleted)
                                dbHelper.updateReminder(toggled)
                                if (toggled.isCompleted) {
                                    notificationService.cancelReminder(toggled.id)
                                } else {
                                    notificationService.scheduleReminder(toggled)
                                }
                                loadReminders()
                            },
                            onClick = {
                                reminderToEdit = reminder
                                currentSubScreen = "edit"
                            },
                            onDelete = {
                                dbHelper.deleteReminder(reminder.id)
                                notificationService.cancelReminder(reminder.id)
                                loadReminders()
                                Toast.makeText(context, "Reminder deleted", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderCard(
    reminder: ReminderItem,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (reminder.priority) {
        "HIGH" -> AppColors.ErrorRed
        "MEDIUM" -> AppColors.ElectricBlue
        else -> AppColors.SuccessGreen
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(priorityColor)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Checkbox(
                        checked = reminder.isCompleted,
                        onCheckedChange = { onToggleComplete() }
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = reminder.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (reminder.isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                        )
                        if (!reminder.description.isNullOrBlank()) {
                            Text(
                                text = reminder.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormatter.format(Date(reminder.dueTime)),
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.ElectricBlue
                            )
                            if (reminder.recurringType != "NONE") {
                                Surface(
                                    color = AppColors.ElectricBlue.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = reminder.recurringType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppColors.ElectricBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = AppColors.ErrorRed)
                }
            }
        }
    }
}
