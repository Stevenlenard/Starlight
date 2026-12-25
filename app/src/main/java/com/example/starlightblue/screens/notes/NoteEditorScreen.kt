package com.example.starlightblue.screens.notes

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.NoteItem
import com.example.starlightblue.services.LocalStorageService
import com.example.starlightblue.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

data class NoteLineInfo(
    val index: Int,
    val rawLine: String,
    val isChecklist: Boolean,
    val isChecked: Boolean,
    val itemText: String
)

fun parseNoteLines(content: String): List<NoteLineInfo> {
    val lines = content.split("\n")
    return lines.mapIndexed { index, line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("[ ] ") || trimmed.startsWith("☐ ") -> {
                val text = if (trimmed.startsWith("[ ] ")) line.substringAfter("[ ] ") else line.substringAfter("☐ ")
                NoteLineInfo(index, line, isChecklist = true, isChecked = false, itemText = text)
            }
            trimmed.startsWith("[x] ") || trimmed.startsWith("[X] ") || trimmed.startsWith("☑ ") -> {
                val text = when {
                    trimmed.startsWith("[x] ") -> line.substringAfter("[x] ")
                    trimmed.startsWith("[X] ") -> line.substringAfter("[X] ")
                    else -> line.substringAfter("☑ ")
                }
                NoteLineInfo(index, line, isChecklist = true, isChecked = true, itemText = text)
            }
            else -> NoteLineInfo(index, line, isChecklist = false, isChecked = false, itemText = line)
        }
    }
}

fun addChecklistItem(currentContent: String): String {
    return if (currentContent.isEmpty()) {
        "[ ] "
    } else if (currentContent.endsWith("\n")) {
        "${currentContent}[ ] "
    } else {
        "${currentContent}\n[ ] "
    }
}

fun toggleChecklistItem(content: String, targetLineIndex: Int): String {
    val lines = content.split("\n").toMutableList()
    if (targetLineIndex in lines.indices) {
        val line = lines[targetLineIndex]
        val trimmed = line.trimStart()
        val isChecked = trimmed.startsWith("[x] ") || trimmed.startsWith("[X] ") || trimmed.startsWith("☑ ")

        val text = when {
            trimmed.startsWith("[x] ") -> line.substringAfter("[x] ")
            trimmed.startsWith("[X] ") -> line.substringAfter("[X] ")
            trimmed.startsWith("☑ ") -> line.substringAfter("☑ ")
            trimmed.startsWith("[ ] ") -> line.substringAfter("[ ] ")
            trimmed.startsWith("☐ ") -> line.substringAfter("☐ ")
            else -> line
        }

        lines[targetLineIndex] = if (isChecked) "[ ] $text" else "[x] $text"
    }
    return lines.joinToString("\n")
}

fun updateChecklistItemText(content: String, targetLineIndex: Int, newText: String): String {
    val lines = content.split("\n").toMutableList()
    if (targetLineIndex in lines.indices) {
        val line = lines[targetLineIndex]
        val trimmed = line.trimStart()
        val prefix = when {
            trimmed.startsWith("[x] ") || trimmed.startsWith("[X] ") || trimmed.startsWith("☑ ") -> "[x] "
            else -> "[ ] "
        }
        lines[targetLineIndex] = "$prefix$newText"
    }
    return lines.joinToString("\n")
}

fun removeLine(content: String, targetLineIndex: Int): String {
    val lines = content.split("\n").toMutableList()
    if (targetLineIndex in lines.indices) {
        lines.removeAt(targetLineIndex)
    }
    return lines.joinToString("\n")
}

fun handleContentChange(oldContent: String, newContent: String): String {
    if (newContent.length == oldContent.length + 1 && newContent.endsWith("\n")) {
        val lines = oldContent.split("\n")
        val lastLine = lines.lastOrNull()?.trimStart() ?: ""
        if (lastLine.startsWith("[ ] ") || lastLine.startsWith("[x] ") || lastLine.startsWith("[X] ") || lastLine.startsWith("☐ ") || lastLine.startsWith("☑ ")) {
            return "$newContent[ ] "
        }
    }
    return newContent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteToEdit: NoteItem? = null,
    onSave: (NoteItem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val localStorage = remember { LocalStorageService(context) }
    val dbHelper = remember { DatabaseHelper.getInstance(context) }

    val noteId = remember { noteToEdit?.id ?: UUID.randomUUID().toString() }
    val createdTimestamp = remember { noteToEdit?.timestamp ?: System.currentTimeMillis() }

    var title by remember { mutableStateOf(noteToEdit?.title ?: "") }
    var content by remember { mutableStateOf(noteToEdit?.content ?: "") }
    var category by remember { mutableStateOf(noteToEdit?.category ?: "General") }
    var color by remember { mutableStateOf(noteToEdit?.color ?: "#087BFF") }
    var isPinned by remember { mutableStateOf(noteToEdit?.isPinned ?: false) }
    val showOnDashboard = remember { noteToEdit?.showOnDashboard ?: false }

    var showDraftBanner by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf("") }

    val sapphireColors = listOf(
        "#087BFF" to "Electric Blue",
        "#092B69" to "Deep Sapphire",
        "#1049A0" to "Royal Sapphire",
        "#49B9FF" to "Starlight Blue",
        "#10B981" to "Emerald",
        "#8B5CF6" to "Amethyst"
    )

    fun saveCurrentNoteToDatabase(): NoteItem? {
        if (title.isBlank() && content.isBlank() && noteToEdit == null) return null
        val effectiveTitle = if (title.isBlank()) "Untitled Note" else title
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = noteId,
            title = effectiveTitle,
            content = content,
            category = category.ifBlank { "General" },
            isPinned = isPinned,
            showOnDashboard = showOnDashboard,
            color = color,
            timestamp = createdTimestamp,
            updatedAt = now
        )
        dbHelper.insertNote(note)
        if (noteToEdit == null) {
            localStorage.clearNoteDraft()
        }
        return note
    }

    val currentTitle by rememberUpdatedState(title)
    val currentContent by rememberUpdatedState(content)
    val currentCategory by rememberUpdatedState(category)
    val currentColor by rememberUpdatedState(color)
    val currentIsPinned by rememberUpdatedState(isPinned)

    DisposableEffect(Unit) {
        onDispose {
            if (currentTitle.isNotBlank() || currentContent.isNotBlank() || noteToEdit != null) {
                val effectiveTitle = if (currentTitle.isBlank()) "Untitled Note" else currentTitle
                val now = System.currentTimeMillis()
                val note = NoteItem(
                    id = noteId,
                    title = effectiveTitle,
                    content = currentContent,
                    category = currentCategory.ifBlank { "General" },
                    isPinned = currentIsPinned,
                    showOnDashboard = showOnDashboard,
                    color = currentColor,
                    timestamp = createdTimestamp,
                    updatedAt = now
                )
                dbHelper.insertNote(note)
                if (noteToEdit == null) {
                    localStorage.clearNoteDraft()
                }
            }
        }
    }

    BackHandler {
        saveCurrentNoteToDatabase()
        onBack()
    }

    // Check for draft on new note creation if noteToEdit is null
    LaunchedEffect(Unit) {
        if (noteToEdit == null) {
            val draft = localStorage.getNoteDraft()
            if (draft != null) {
                title = draft.title
                content = draft.content
                category = draft.category ?: "General"
                color = draft.color ?: "#087BFF"
                showDraftBanner = true
            }
        }
    }

    // Auto-save draft and persist to database while typing
    LaunchedEffect(title, content, category, color, isPinned) {
        if (title.isNotBlank() || content.isNotBlank() || noteToEdit != null) {
            delay(500L)
            saveStatus = "Saving..."
            val effectiveTitle = if (title.isBlank()) "Untitled Note" else title
            val now = System.currentTimeMillis()
            val note = NoteItem(
                id = noteId,
                title = effectiveTitle,
                content = content,
                category = category.ifBlank { "General" },
                isPinned = isPinned,
                showOnDashboard = showOnDashboard,
                color = color,
                timestamp = createdTimestamp,
                updatedAt = now
            )
            withContext(Dispatchers.IO) {
                dbHelper.insertNote(note)
            }
            saveStatus = "Saved"
            if (noteToEdit == null) {
                localStorage.clearNoteDraft()
            }
        }
    }

    val scrollState = rememberScrollState()

    // Automatically scroll to keep current typing position visible when typing at bottom of note
    LaunchedEffect(content.length) {
        if (content.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val parsedLines = remember(content) { parseNoteLines(content) }
    val hasChecklistItems = remember(parsedLines) { parsedLines.any { it.isChecklist } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (noteToEdit == null) "New Note" else "Edit Note", fontWeight = FontWeight.Bold)
                        if (saveStatus.isNotBlank()) {
                            Text(
                                text = saveStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (saveStatus == "Saving...") AppColors.ElectricBlue else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        saveCurrentNoteToDatabase()
                        onBack()
                    }) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { content = addChecklistItem(content) }) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = "Add Checklist Item",
                            tint = AppColors.ElectricBlue
                        )
                    }
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin",
                            tint = if (isPinned) AppColors.ElectricBlue else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        val savedNote = saveCurrentNoteToDatabase()
                        if (savedNote != null) {
                            onSave(savedNote)
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(imageVector = Icons.Rounded.Check, contentDescription = "Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showDraftBanner) {
                Surface(
                    color = AppColors.ElectricBlue.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Restored unfinished draft", style = MaterialTheme.typography.bodyMedium, color = AppColors.ElectricBlue)
                        TextButton(onClick = {
                            localStorage.clearNoteDraft()
                            title = ""
                            content = ""
                            showDraftBanner = false
                        }) {
                            Text("Discard", color = AppColors.ErrorRed)
                        }
                    }
                }
            }

            // Note Controls Section Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category Selection
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Color Palette Picker for Sapphire Card Customization
                    Text("Sapphire Theme Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        sapphireColors.forEach { (hex, name) ->
                            val isSelected = color == hex
                            val cardColor = try { Color(hex.toColorInt()) } catch (e: Exception) { AppColors.ElectricBlue }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(cardColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { color = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(imageVector = Icons.Rounded.Check, contentDescription = name, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Note Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Note Content Editor Card with Interactive Checklist
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Note Content", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                         TextButton(
                            onClick = { content = addChecklistItem(content) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Add Checklist Item", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedTextField(
                        value = content,
                        onValueChange = { newContent ->
                            content = handleContentChange(content, newContent)
                        },
                        placeholder = { Text("Write your note, markdown, or thoughts...") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.None
                            )
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 40,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (hasChecklistItems) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            "Interactive Checklist",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.ElectricBlue
                        )
                        parsedLines.forEach { noteLine ->
                            if (noteLine.isChecklist) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = noteLine.isChecked,
                                        onCheckedChange = {
                                            content = toggleChecklistItem(content, noteLine.index)
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = AppColors.ElectricBlue,
                                            uncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )
                                    OutlinedTextField(
                                        value = noteLine.itemText,
                                        onValueChange = { newText ->
                                            content = updateChecklistItemText(content, noteLine.index, newText)
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            textDecoration = if (noteLine.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (noteLine.isChecked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    IconButton(
                                        onClick = { content = removeLine(content, noteLine.index) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove Item",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
