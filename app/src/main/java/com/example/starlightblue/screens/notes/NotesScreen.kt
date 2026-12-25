package com.example.starlightblue.screens.notes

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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.ConfigurationCompat
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.NoteItem
import com.example.starlightblue.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen() {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }

    var notes by remember { mutableStateOf(listOf<NoteItem>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    var currentSubScreen by remember { mutableStateOf("main") } // "main", "add", "edit"
    var noteToEdit by remember { mutableStateOf<NoteItem?>(null) }
    var notePendingPinDialog by remember { mutableStateOf<NoteItem?>(null) }
    var showManageDashboardPins by remember { mutableStateOf(false) }

    fun loadNotes() {
        notes = dbHelper.getAllNotes()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadNotes()
    }

    val categories = listOf("All") + notes.mapNotNull { it.category }.distinct()

    val filteredNotes = notes.filter { note ->
        val matchesCategory = selectedCategory == "All" || note.category == selectedCategory
        val matchesSearch = searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    when (currentSubScreen) {
        "add" -> {
            NoteEditorScreen(
                onSave = {
                    loadNotes()
                    currentSubScreen = "main"
                },
                onBack = {
                    loadNotes()
                    currentSubScreen = "main"
                }
            )
            return
        }
        "edit" -> {
            NoteEditorScreen(
                noteToEdit = noteToEdit,
                onSave = {
                    loadNotes()
                    currentSubScreen = "main"
                },
                onBack = {
                    loadNotes()
                    currentSubScreen = "main"
                }
            )
            return
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notes & Markdown", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showManageDashboardPins = true }) {
                        Icon(imageVector = Icons.Rounded.Dashboard, contentDescription = "Manage Dashboard Pins")
                    }
                    IconButton(onClick = { loadNotes() }) {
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
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Note")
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search notes by title or content...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                },
                leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search", modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(22.dp)) {
                            Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                        }
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.ElectricBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Rounded.Note, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No notes found", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onClick = {
                                noteToEdit = note
                                currentSubScreen = "edit"
                            },
                            onPinToggle = {
                                val newPinnedState = !note.isPinned
                                val updated = note.copy(isPinned = newPinnedState, showOnDashboard = newPinnedState, updatedAt = System.currentTimeMillis())
                                dbHelper.updateNote(updated)
                                loadNotes()
                                Toast.makeText(context, if (newPinnedState) "Note pinned to Dashboard" else "Note unpinned", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = {
                                dbHelper.deleteNote(note.id)
                                loadNotes()
                                Toast.makeText(context, "Note deleted", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    if (notePendingPinDialog != null) {
        AlertDialog(
            onDismissRequest = { notePendingPinDialog = null },
            title = { Text("Display on Dashboard?", fontWeight = FontWeight.Bold) },
            text = { Text("Do you want to display this pinned note on your Dashboard?") },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = notePendingPinDialog!!.copy(isPinned = true, showOnDashboard = true, updatedAt = System.currentTimeMillis())
                        dbHelper.updateNote(updated)
                        loadNotes()
                        notePendingPinDialog = null
                        Toast.makeText(context, "Pinned & added to Dashboard", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Yes, Display on Dashboard")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val updated = notePendingPinDialog!!.copy(isPinned = true, showOnDashboard = false, updatedAt = System.currentTimeMillis())
                        dbHelper.updateNote(updated)
                        loadNotes()
                        notePendingPinDialog = null
                        Toast.makeText(context, "Pinned (Dashboard excluded)", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("No, Keep Pinned Only")
                }
            }
        )
    }

    if (showManageDashboardPins) {
        val pinnedNotesList = remember(notes) { notes.filter { it.isPinned } }
        AlertDialog(
            onDismissRequest = { showManageDashboardPins = false },
            title = { Text("Manage Dashboard Pins", fontWeight = FontWeight.Bold) },
            text = {
                if (pinnedNotesList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No pinned notes available.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pinnedNotesList, key = { it.id }) { note ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(note.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = note.showOnDashboard,
                                    onCheckedChange = { checked ->
                                        val updated = note.copy(showOnDashboard = checked, updatedAt = System.currentTimeMillis())
                                        dbHelper.updateNote(updated)
                                        loadNotes()
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppColors.ElectricBlue)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showManageDashboardPins = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
fun NoteCard(
    note: NoteItem,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val cardColor = try {
        Color((note.color ?: "#087BFF").toColorInt())
    } catch (e: Exception) {
        AppColors.ElectricBlue
    }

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
                    .background(cardColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (note.isPinned) {
                            Icon(imageVector = Icons.Rounded.PushPin, contentDescription = "Pinned", tint = AppColors.ElectricBlue, modifier = Modifier.size(16.dp))
                        }
                        if (note.showOnDashboard) {
                            Surface(
                                color = AppColors.ElectricBlue.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Dashboard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppColors.ElectricBlue,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = onPinToggle, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin Toggle",
                                tint = if (note.isPinned) AppColors.ElectricBlue else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = AppColors.ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                val formattedContent = remember(note.content) {
                    note.content
                        .replace("[ ] ", "☐ ")
                        .replace("[x] ", "☑ ")
                        .replace("[X] ", "☑ ")
                }

                Text(
                    text = formattedContent,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.None
                        )
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!note.category.isNullOrBlank()) {
                        Surface(
                            color = cardColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = cardColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
                    val dateStr = dateFormatter.format(Date(note.updatedAt))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
