package com.example.starlightblue.screens.journal

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.JournalEntryItem
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.widgets.VintagePostageStampPhotoWidget
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen() {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }

    var journalEntries by remember { mutableStateOf(listOf<JournalEntryItem>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var sortNewestFirst by remember { mutableStateOf(true) }

    var currentSubScreen by remember { mutableStateOf("main") } // "main", "add", "edit", "detail"
    var selectedEntry by remember { mutableStateOf<JournalEntryItem?>(null) }

    fun loadEntries() {
        val list = dbHelper.getAllJournalEntries()
        journalEntries = if (sortNewestFirst) {
            list.sortedByDescending { it.timestamp }
        } else {
            list.sortedBy { it.timestamp }
        }
    }

    LaunchedEffect(sortNewestFirst) {
        loadEntries()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadEntries()
    }

    val categories = listOf("All") + journalEntries.mapNotNull { it.category }.distinct()

    val filteredEntries = journalEntries.filter { entry ->
        val matchesCategory = selectedCategory == "All" || entry.category == selectedCategory
        val matchesSearch = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.content.contains(searchQuery, ignoreCase = true) ||
                (entry.location != null && entry.location.contains(searchQuery, ignoreCase = true))
        matchesCategory && matchesSearch
    }

    when (currentSubScreen) {
        "add" -> {
            JournalEditorScreen(
                onSave = { newEntry ->
                    dbHelper.insertJournalEntry(newEntry)
                    loadEntries()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Journal entry saved", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "main" }
            )
            return
        }
        "edit" -> {
            JournalEditorScreen(
                journalEntryToEdit = selectedEntry,
                onSave = { updated ->
                    dbHelper.insertJournalEntry(updated)
                    loadEntries()
                    selectedEntry = updated
                    currentSubScreen = "detail"
                    Toast.makeText(context, "Journal entry updated", Toast.LENGTH_SHORT).show()
                },
                onBack = { currentSubScreen = "detail" }
            )
            return
        }
        "detail" -> {
            selectedEntry?.let { entry ->
                JournalDetailScreen(
                    entry = entry,
                    onEdit = { currentSubScreen = "edit" },
                    onDelete = {
                        dbHelper.deleteJournalEntry(entry.id)
                        loadEntries()
                        currentSubScreen = "main"
                        Toast.makeText(context, "Journal entry deleted", Toast.LENGTH_SHORT).show()
                    },
                    onBack = { currentSubScreen = "main" }
                )
                return
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Journal & Scrapbook Diary", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { sortNewestFirst = !sortNewestFirst }) {
                        Icon(
                            imageVector = if (sortNewestFirst) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            contentDescription = "Sort Order"
                        )
                    }
                    IconButton(onClick = { loadEntries() }) {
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
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "New Journal Entry")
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
                placeholder = { Text("Search journal notebook, thoughts, location...") },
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

            if (categories.size > 2) {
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
            }

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Rounded.Book, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No journal notebook entries found", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            dbHelper = dbHelper,
                            onClick = {
                                selectedEntry = entry
                                currentSubScreen = "detail"
                            },
                            onDelete = {
                                dbHelper.deleteJournalEntry(entry.id)
                                loadEntries()
                                Toast.makeText(context, "Journal entry deleted", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JournalEntryCard(
    entry: JournalEntryItem,
    dbHelper: DatabaseHelper,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val themeMode = remember { com.example.starlightblue.services.LocalStorageService(context).getThemeMode() }
    val isDarkTheme = themeMode == "vangogh" || themeMode == "sapphire"

    val cardBg = if (isDarkTheme) AppColors.DeepSapphire else MaterialTheme.colorScheme.surface
    val cardBorder = if (isDarkTheme) AppColors.StarGold else Color(0xFFCBD5E1)
    val titleColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
    val dateColor = if (isDarkTheme) AppColors.StarGold else MaterialTheme.colorScheme.primary
    val contentColor = if (isDarkTheme) AppColors.IceBlue.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)

    val dateStr = remember(entry.timestamp) {
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val objects = remember(entry.id) { dbHelper.getScrapbookObjectsForJournal(entry.id) }
    val firstPhoto = remember(objects) { objects.find { it.type.equals("PHOTO", ignoreCase = true) } }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(1.2.dp, cardBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (firstPhoto != null) {
                VintagePostageStampPhotoWidget(
                    photoUri = firstPhoto.content,
                    caption = null,
                    timestamp = entry.timestamp,
                    modifier = Modifier.width(105.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = titleColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (entry.isPinned) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = dateColor, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AppColors.ErrorRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    text = "📅 $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = dateColor
                )

                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
