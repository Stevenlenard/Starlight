package com.example.starlightblue.screens.journal

import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.JournalEntryItem
import com.example.starlightblue.models.JournalPhotoItem
import com.example.starlightblue.models.ScrapbookObjectItem
import com.example.starlightblue.services.LocalStorageService
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.widgets.SpiralNotebookCanvas
import com.example.starlightblue.widgets.StarryNightBackground
import com.example.starlightblue.widgets.VintagePostageStampPhotoWidget
import java.io.File
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import java.io.FileOutputStream
import java.util.UUID

enum class ScrapbookObjectType { PHOTO, TEXT, STICKER }

data class ScrapbookObject(
    val id: String,
    val type: ScrapbookObjectType,
    var content: String,
    var posX: Float,
    var posY: Float,
    var width: Float,
    var height: Float,
    var rotation: Float,
    var layerOrder: Int,
    var textStyle: String? = null,
    var pageNumber: Int = 1
)

/**
 * Highly optimized, zero-lag draggable object wrapper.
 * Uses local mutable state and graphicsLayer translation for 60 FPS buttery smooth drag performance.
 */
@Composable
fun DraggableScrapbookObjectWrapper(
    obj: ScrapbookObject,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onPositionChanged: (Float, Float) -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onResize: () -> Unit,
    onLayerChange: () -> Unit,
    onDuplicate: () -> Unit,
    content: @Composable () -> Unit
) {
    var offsetX by remember(obj.id, obj.posX) { mutableFloatStateOf(obj.posX) }
    var offsetY by remember(obj.id, obj.posY) { mutableFloatStateOf(obj.posY) }

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = offsetX
                translationY = offsetY
                rotationZ = obj.rotation
            }
            .size(obj.width.dp, obj.height.dp)
            .drawWithContent {
                drawContent()
                if (isSelected) {
                    val stroke = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                    drawRect(color = Color(0xFF0072FF), style = stroke)
                }
            }
            .pointerInput(obj.id) {
                detectDragGestures(
                    onDragStart = {
                        onSelect()
                    },
                    onDragEnd = {
                        onPositionChanged(offsetX, offsetY)
                    },
                    onDragCancel = {
                        onPositionChanged(offsetX, offsetY)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(-20f, 650f)
                        offsetY = (offsetY + dragAmount.y).coerceIn(-20f, 1000f)
                    }
                )
            }
            .clickable { onSelect() }
    ) {
        content()

        // Selection handles
        if (isSelected) {
            // Top-Left Rotate Handle
            IconButton(
                onClick = onRotate,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(26.dp)
                    .background(AppColors.DeepSapphire, CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = "Rotate",
                    tint = AppColors.StarGold,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Top-Right Delete Handle
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
                    .background(AppColors.ErrorRed, CircleShape)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Bottom-Right Resize Handle
            IconButton(
                onClick = onResize,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .background(AppColors.ElectricBlue, CircleShape)
            ) {
                Icon(
                    Icons.Rounded.OpenInFull,
                    contentDescription = "Resize",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Bottom-Left Layer Handle
            IconButton(
                onClick = onLayerChange,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(26.dp)
                    .background(AppColors.DeepSapphire, CircleShape)
            ) {
                Icon(
                    Icons.Rounded.Layers,
                    contentDescription = "Layer",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Top-Center Duplicate Handle
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(26.dp)
                    .background(AppColors.ElectricBlue, CircleShape)
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Duplicate",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEditorScreen(
    journalEntryToEdit: JournalEntryItem? = null,
    onSave: (JournalEntryItem) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val localStorage = remember { LocalStorageService(context) }

    val entryId = remember { journalEntryToEdit?.id ?: UUID.randomUUID().toString() }

    var title by remember { mutableStateOf(journalEntryToEdit?.title ?: "") }
    var content by remember { mutableStateOf(journalEntryToEdit?.content ?: "") }
    var category by remember { mutableStateOf(journalEntryToEdit?.category ?: "Personal") }
    var mood by remember { mutableStateOf(journalEntryToEdit?.mood ?: "None") }
    var weather by remember { mutableStateOf(journalEntryToEdit?.weather ?: "None") }
    var location by remember { mutableStateOf(journalEntryToEdit?.location ?: "") }
    var activePaperStyle by remember { mutableStateOf(journalEntryToEdit?.backgroundStyle ?: "Classic Notebook") }
    var showDraftBanner by remember { mutableStateOf(false) }

    // Persistent Canvas Objects List (Single Unified Canvas containing Text, Photos & Stickers)
    var canvasObjects by remember(entryId) {
        val dbObjects = dbHelper.getScrapbookObjectsForJournal(entryId)
        Log.d("StarlightJournal", "LOAD: entry=$entryId, loadedObjects=${dbObjects.size}")

        val objects = dbObjects.map { item ->
            val type = when (item.type.uppercase()) {
                "STICKER" -> ScrapbookObjectType.STICKER
                "TEXT" -> ScrapbookObjectType.TEXT
                else -> ScrapbookObjectType.PHOTO
            }
            ScrapbookObject(
                id = item.id,
                type = type,
                content = item.content,
                posX = item.posX,
                posY = item.posY,
                width = item.width,
                height = item.height,
                rotation = item.rotation,
                layerOrder = item.layerOrder,
                textStyle = item.textStyle,
                pageNumber = item.pageNumber.coerceAtLeast(1)
            )
        }.toMutableList()

        // Handle legacy entries with no scrapbook objects in SQLite
        if (objects.isEmpty()) {
            val raw = journalEntryToEdit?.content?.ifBlank { null }
            if (raw != null) {
                if (raw.contains("Page 1:\n") || raw.contains("Page 2:\n")) {
                    val blocks = raw.split("\n\nPage ")
                    blocks.forEachIndexed { idx, block ->
                        val pNum = idx + 1
                        val textStr = if (block.contains(":\n")) block.substringAfter(":\n").trim() else block.trim()
                        if (textStr.isNotBlank()) {
                            objects.add(
                                ScrapbookObject(
                                    id = UUID.randomUUID().toString(),
                                    type = ScrapbookObjectType.TEXT,
                                    content = textStr,
                                    posX = 15f,
                                    posY = 20f,
                                    width = 280f,
                                    height = 140f,
                                    rotation = 0f,
                                    layerOrder = 0,
                                    textStyle = "#14213D",
                                    pageNumber = pNum
                                )
                            )
                        }
                    }
                } else {
                    objects.add(
                        ScrapbookObject(
                            id = UUID.randomUUID().toString(),
                            type = ScrapbookObjectType.TEXT,
                            content = raw,
                            posX = 15f,
                            posY = 20f,
                            width = 280f,
                            height = 140f,
                            rotation = 0f,
                            layerOrder = 0,
                            textStyle = "#14213D",
                            pageNumber = 1
                        )
                    )
                }
            } else {
                objects.add(
                    ScrapbookObject(
                        id = UUID.randomUUID().toString(),
                        type = ScrapbookObjectType.TEXT,
                        content = "",
                        posX = 15f,
                        posY = 20f,
                        width = 280f,
                        height = 140f,
                        rotation = 0f,
                        layerOrder = 0,
                        textStyle = "#14213D",
                        pageNumber = 1
                    )
                )
            }
        }

        // Ensure every existing page has a primary text object for writing thoughts directly on paper
        val maxPage = objects.maxOfOrNull { it.pageNumber }?.coerceAtLeast(1) ?: 1
        for (p in 1..maxPage) {
            if (objects.none { it.pageNumber == p && it.type == ScrapbookObjectType.TEXT }) {
                objects.add(
                    ScrapbookObject(
                        id = UUID.randomUUID().toString(),
                        type = ScrapbookObjectType.TEXT,
                        content = "",
                        posX = 15f,
                        posY = 20f,
                        width = 280f,
                        height = 140f,
                        rotation = 0f,
                        layerOrder = 0,
                        textStyle = "#14213D",
                        pageNumber = p
                    )
                )
            }
        }
        mutableStateOf(objects.toList())
    }

    var selectedObjectId by remember { mutableStateOf<String?>(null) }
    var currentPage by remember { mutableIntStateOf(1) }
    val totalPages = remember(canvasObjects) { canvasObjects.maxOfOrNull { it.pageNumber }?.coerceAtLeast(1) ?: 1 }

    var showPhotoSourceModal by remember { mutableStateOf(false) }
    var showTextModal by remember { mutableStateOf(false) }
    var showStickerModal by remember { mutableStateOf(false) }
    var showLayoutModal by remember { mutableStateOf(false) }
    var showBackgroundModal by remember { mutableStateOf(false) }

    var textSnippetInput by remember { mutableStateOf("") }
    var selectedTextColor by remember { mutableStateOf("#14213D") }
    var editingTextObjId by remember { mutableStateOf<String?>(null) }
    var tempCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    var expandedMood by remember { mutableStateOf(false) }
    var expandedWeather by remember { mutableStateOf(false) }

    val categories = listOf("Personal", "Travel", "Work", "Reflections", "Dreams", "Memories")
    val moods = listOf("None", "😊 Happy", "😌 Peaceful", "🤔 Thoughtful", "🤩 Inspired", "😔 Melancholy", "⚡ Energetic", "☕ Cozy")
    val weathers = listOf("None", "☀️ Sunny", "⛅ Cloudy", "🌧️ Rainy", "🌩️ Stormy", "❄️ Snowy", "🌙 Starry")

    val isDarkBackground = activePaperStyle == "Sapphire Scrapbook"
    val notebookTextColor = if (isDarkBackground) Color(0xFFF8FAFC) else Color(0xFF14213D)
    val labelTextColor = if (isDarkBackground) AppColors.StarGold else Color(0xFF475569)

    LaunchedEffect(Unit) {
        if (journalEntryToEdit == null) {
            val draft = localStorage.getJournalDraft()
            if (draft != null) {
                title = draft.title
                content = draft.content
                mood = draft.mood ?: "None"
                weather = draft.weather ?: "None"
                location = draft.location ?: ""
                category = draft.category ?: "Personal"
                showDraftBanner = true
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                val photoFile = File(context.filesDir, "journal_photo_${System.currentTimeMillis()}.jpg")
                val outputStream = FileOutputStream(photoFile)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()

                val newObj = ScrapbookObject(
                    id = UUID.randomUUID().toString(),
                    type = ScrapbookObjectType.PHOTO,
                    content = photoFile.absolutePath,
                    posX = (canvasObjects.size * 25f) % 160f + 15f,
                    posY = (canvasObjects.size * 30f) % 180f + 150f,
                    width = 175f,
                    height = 185f,
                    rotation = 0f,
                    layerOrder = canvasObjects.size,
                    pageNumber = currentPage
                )
                canvasObjects = canvasObjects + newObj
                selectedObjectId = newObj.id
                Toast.makeText(context, "Vintage stamp photo added to notebook", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to attach photo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUriString != null) {
            val sourceUri = Uri.parse(tempCameraUriString)
            val photoFile = File(context.filesDir, "journal_photo_${System.currentTimeMillis()}.jpg")
            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                val outputStream = FileOutputStream(photoFile)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()

                val newObj = ScrapbookObject(
                    id = UUID.randomUUID().toString(),
                    type = ScrapbookObjectType.PHOTO,
                    content = photoFile.absolutePath,
                    posX = (canvasObjects.size * 25f) % 160f + 15f,
                    posY = (canvasObjects.size * 30f) % 180f + 150f,
                    width = 175f,
                    height = 185f,
                    rotation = 0f,
                    layerOrder = canvasObjects.size,
                    pageNumber = currentPage
                )
                canvasObjects = canvasObjects + newObj
                selectedObjectId = newObj.id
                Toast.makeText(context, "Camera photo stamp added to notebook", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save camera photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchCamera() {
        try {
            val photoFile = File(context.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            tempCameraUriString = uri.toString()
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not launch camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val themeMode = remember { localStorage.getThemeMode() }
    val isVanGogh = themeMode == "vangogh"
    val topBarColor = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.primary
    val bottomBarColor = if (isVanGogh) AppColors.DeepSapphire else MaterialTheme.colorScheme.primary
    val accentTint = if (isVanGogh) AppColors.StarGold else Color.White

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (journalEntryToEdit == null) "New Journal Entry" else "Edit Journal Entry",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "Title cannot be empty", Toast.LENGTH_SHORT).show()
                            return@IconButton
                        }
                        val now = System.currentTimeMillis()
                        val savedContent = (1..totalPages).mapNotNull { pageNum ->
                            val pageTexts = canvasObjects
                                .filter { it.pageNumber == pageNum && it.type == ScrapbookObjectType.TEXT }
                                .joinToString("\n") { it.content }
                                .trim()
                            if (pageTexts.isNotBlank()) "Page $pageNum:\n$pageTexts" else null
                        }.joinToString("\n\n").ifBlank { "Journal Entry" }

                        Log.d("StarlightJournal", "SAVE: entry=$entryId, page=$currentPage, totalPages=$totalPages, objects=${canvasObjects.size}")

                        val entry = JournalEntryItem(
                            id = entryId,
                            title = title,
                            content = savedContent,
                            mood = if (mood == "None") null else mood,
                            weather = if (weather == "None") null else weather,
                            location = location.takeIf { it.isNotBlank() },
                            category = category,
                            timestamp = journalEntryToEdit?.timestamp ?: now,
                            updatedAt = now,
                            isPinned = journalEntryToEdit?.isPinned ?: false,
                            backgroundStyle = activePaperStyle
                        )
                        dbHelper.insertJournalEntry(entry)

                        // Save Scrapbook Canvas Objects to SQLite database via atomic transaction
                        val dbObjects = canvasObjects.map { obj ->
                            ScrapbookObjectItem(
                                id = obj.id,
                                journalId = entryId,
                                type = obj.type.name,
                                content = obj.content,
                                posX = obj.posX,
                                posY = obj.posY,
                                width = obj.width,
                                height = obj.height,
                                rotation = obj.rotation,
                                layerOrder = obj.layerOrder,
                                textStyle = obj.textStyle,
                                pageNumber = obj.pageNumber
                            )
                        }
                        dbHelper.saveScrapbookObjectsForJournal(entryId, dbObjects)
                        Log.d("StarlightJournal", "DATABASE: entry=$entryId, page=$currentPage, savedObjects=${dbObjects.size}")

                        if (journalEntryToEdit == null) {
                            localStorage.clearJournalDraft()
                        }
                        onSave(entry)
                    }) {
                        Icon(imageVector = Icons.Rounded.Check, contentDescription = "Save", tint = accentTint)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = topBarColor)
            )
        },
        bottomBar = {
            Surface(
                color = bottomBarColor,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showPhotoSourceModal = true }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = "Add Photo", tint = accentTint, modifier = Modifier.size(22.dp))
                            Text("Add Photo", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                    }
                    TextButton(onClick = {
                        editingTextObjId = null
                        textSnippetInput = ""
                        showTextModal = true
                    }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Title, contentDescription = "Text", tint = Color.White, modifier = Modifier.size(22.dp))
                            Text("Text", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                    }
                    TextButton(onClick = { showStickerModal = true }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Star, contentDescription = "Sticker", tint = Color.White, modifier = Modifier.size(22.dp))
                            Text("Sticker", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                    }
                    TextButton(onClick = { showLayoutModal = true }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = "Layout", tint = Color.White, modifier = Modifier.size(22.dp))
                            Text("Layout", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                    }
                    TextButton(onClick = { showBackgroundModal = true }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Palette, contentDescription = "Background", tint = Color.White, modifier = Modifier.size(22.dp))
                            Text("Background", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val mainEditorContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Text("Restored journal draft", style = MaterialTheme.typography.bodyMedium, color = AppColors.ElectricBlue)
                            TextButton(onClick = {
                                localStorage.clearJournalDraft()
                                title = ""
                                content = ""
                                showDraftBanner = false
                            }) {
                                Text("Discard", color = AppColors.ErrorRed)
                            }
                        }
                    }
                }

                // Single Unified Digital Scrapbook Notebook Page Workspace
                SpiralNotebookCanvas(paperStyle = activePaperStyle) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    // Multi-Page Notebook Header Navigation Bar (Left Arrow < | Page X of Y | Right Arrow >)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDarkBackground) Color(0xFF1E293B) else Color(0xFFFAF5E8),
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                1.dp,
                                if (isDarkBackground) AppColors.StarGold.copy(alpha = 0.4f) else Color(0xFFD4C3A3)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Arrow (<) - Disabled on Page 1
                        IconButton(
                            onClick = { if (currentPage > 1) currentPage -= 1 },
                            enabled = currentPage > 1,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous Page",
                                tint = if (currentPage > 1) (if (isDarkBackground) Color.White else Color(0xFF14213D)) else Color.Gray.copy(alpha = 0.4f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Center: Page X of Y Indicator + Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Page $currentPage of $totalPages",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = notebookTextColor
                                )
                            )
                            OutlinedButton(
                                onClick = {
                                    val newPageNum = totalPages + 1
                                    val newPageObj = ScrapbookObject(
                                        id = UUID.randomUUID().toString(),
                                        type = ScrapbookObjectType.TEXT,
                                        content = "Page $newPageNum thoughts...",
                                        posX = 15f,
                                        posY = 20f,
                                        width = 280f,
                                        height = 140f,
                                        rotation = 0f,
                                        layerOrder = 0,
                                        textStyle = "#14213D",
                                        pageNumber = newPageNum
                                    )
                                    canvasObjects = canvasObjects + newPageObj
                                    currentPage = newPageNum
                                    Toast.makeText(context, "Added Page $newPageNum", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(12.dp), tint = AppColors.ElectricBlue)
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("+ Page", fontSize = 11.sp, color = AppColors.ElectricBlue, fontWeight = FontWeight.Bold)
                            }

                            if (totalPages > 1) {
                                IconButton(
                                    onClick = {
                                        val pageToDelete = currentPage
                                        val updatedList = canvasObjects
                                            .filter { it.pageNumber != pageToDelete }
                                            .map { obj ->
                                                if (obj.pageNumber > pageToDelete) {
                                                    obj.copy(pageNumber = obj.pageNumber - 1)
                                                } else obj
                                            }
                                        canvasObjects = updatedList
                                        currentPage = maxOf(1, pageToDelete - 1)
                                        Toast.makeText(context, "Page $pageToDelete deleted", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Page", tint = AppColors.ErrorRed, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        // Right Arrow (>) - Turns to Next Page or Creates New Page on Last Page
                        IconButton(
                            onClick = {
                                if (currentPage < totalPages) {
                                    currentPage += 1
                                } else {
                                    val newPageNum = totalPages + 1
                                    val newPageObj = ScrapbookObject(
                                        id = UUID.randomUUID().toString(),
                                        type = ScrapbookObjectType.TEXT,
                                        content = "Page $newPageNum thoughts...",
                                        posX = 15f,
                                        posY = 20f,
                                        width = 280f,
                                        height = 140f,
                                        rotation = 0f,
                                        layerOrder = 0,
                                        textStyle = "#14213D",
                                        pageNumber = newPageNum
                                    )
                                    canvasObjects = canvasObjects + newPageObj
                                    currentPage = newPageNum
                                    Toast.makeText(context, "Created Page $newPageNum", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next Page",
                                tint = if (isDarkBackground) Color.White else Color(0xFF14213D),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Category Selection Chips Row (Transparent background to let paper lines show)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category:", style = MaterialTheme.typography.labelMedium.copy(color = labelTextColor, fontWeight = FontWeight.Bold))
                        categories.forEach { cat ->
                            val isSelected = category == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = { category = cat },
                                label = { Text(cat, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppColors.ElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.Transparent,
                                    labelColor = notebookTextColor
                                )
                            )
                        }
                    }

                    // Notebook Title Field
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Journal Entry Title...", color = labelTextColor) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = notebookTextColor,
                            unfocusedTextColor = notebookTextColor,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = AppColors.ElectricBlue,
                            unfocusedBorderColor = labelTextColor.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Mood & Weather Dropdowns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Mood Dropdown
                        ExposedDropdownMenuBox(
                            expanded = expandedMood,
                            onExpandedChange = { expandedMood = !expandedMood },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = mood,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Mood", color = labelTextColor) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMood) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = notebookTextColor,
                                    unfocusedTextColor = notebookTextColor,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = AppColors.ElectricBlue,
                                    unfocusedBorderColor = labelTextColor.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedMood,
                                onDismissRequest = { expandedMood = false }
                            ) {
                                moods.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m, color = Color(0xFF14213D)) },
                                        onClick = {
                                            mood = m
                                            expandedMood = false
                                        }
                                    )
                                }
                            }
                        }

                        // Weather Dropdown
                        ExposedDropdownMenuBox(
                            expanded = expandedWeather,
                            onExpandedChange = { expandedWeather = !expandedWeather },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = weather,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Weather", color = labelTextColor) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedWeather) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = notebookTextColor,
                                    unfocusedTextColor = notebookTextColor,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = AppColors.ElectricBlue,
                                    unfocusedBorderColor = labelTextColor.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedWeather,
                                onDismissRequest = { expandedWeather = false }
                            ) {
                                weathers.forEach { w ->
                                    DropdownMenuItem(
                                        text = { Text(w, color = Color(0xFF14213D)) },
                                        onClick = {
                                            weather = w
                                            expandedWeather = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Location Field
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location (Optional)", color = labelTextColor) },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.LocationOn, contentDescription = null, tint = AppColors.ElectricBlue) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = notebookTextColor,
                            unfocusedTextColor = notebookTextColor,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = AppColors.ElectricBlue,
                            unfocusedBorderColor = labelTextColor.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Contextual Selected Object Control Bar
                    if (selectedObjectId != null) {
                        val selObj = canvasObjects.find { it.id == selectedObjectId }
                        if (selObj != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = AppColors.DeepSapphire,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = {
                                        selObj.layerOrder += 1
                                        canvasObjects = canvasObjects.toList()
                                    }) {
                                        Icon(Icons.Rounded.FlipToFront, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Forward", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                    }

                                    TextButton(onClick = {
                                        selObj.layerOrder -= 1
                                        canvasObjects = canvasObjects.toList()
                                    }) {
                                        Icon(Icons.Rounded.FlipToBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Backward", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                    }

                                    TextButton(onClick = {
                                        selObj.rotation = (selObj.rotation + 15f) % 360f
                                        canvasObjects = canvasObjects.toList()
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Rotate", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                    }

                                    TextButton(onClick = {
                                        selObj.width = (selObj.width + 20f).coerceIn(80f, 320f)
                                        selObj.height = (selObj.height + 20f).coerceIn(80f, 320f)
                                        canvasObjects = canvasObjects.toList()
                                    }) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text("Resize", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                    }

                                    if (selObj.type == ScrapbookObjectType.TEXT) {
                                        TextButton(onClick = {
                                            editingTextObjId = selObj.id
                                            textSnippetInput = selObj.content
                                            selectedTextColor = selObj.textStyle ?: "#14213D"
                                            showTextModal = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = AppColors.StarGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("Edit", style = MaterialTheme.typography.labelSmall.copy(color = AppColors.StarGold))
                                        }
                                    }

                                    IconButton(onClick = {
                                        canvasObjects = canvasObjects.filter { it.id != selObj.id }
                                        dbHelper.deleteScrapbookObject(selObj.id)
                                        dbHelper.deleteJournalPhoto(selObj.id)
                                        selectedObjectId = null
                                        Toast.makeText(context, "Scrapbook object removed", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AppColors.ErrorRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Unified Notebook Canvas Surface Area where Scrapbook Elements reside
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(500.dp)
                            .clipToBounds()
                            .clickable { selectedObjectId = null }
                    ) {
                        if (canvasObjects.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                                    .border(
                                        1.2.dp,
                                        if (isDarkBackground) AppColors.StarGold.copy(alpha = 0.3f) else Color(0xFFD4C3A3).copy(alpha = 0.5f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = labelTextColor.copy(alpha = 0.6f),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Unified Notebook Page Workspace",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = notebookTextColor)
                                    )
                                    Text(
                                        "Tap 'Add Photo', 'Text', or 'Sticker' below to add elements and drag smoothly across this page",
                                        style = MaterialTheme.typography.bodySmall.copy(color = labelTextColor, textAlign = TextAlign.Center),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = currentPage,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                                            slideOutHorizontally { width -> -width } + fadeOut()
                                } else {
                                    slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                            slideOutHorizontally { width -> width } + fadeOut()
                                }
                            },
                            label = "PageTurn"
                        ) { activePage ->
                            val sortedObjects = remember(canvasObjects, activePage) {
                                canvasObjects.filter { it.pageNumber == activePage }.sortedBy { it.layerOrder }
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                sortedObjects.forEach { obj ->
                                    val isSel = obj.id == selectedObjectId

                                    DraggableScrapbookObjectWrapper(
                                        obj = obj,
                                        isSelected = isSel,
                                        onSelect = { selectedObjectId = obj.id },
                                        onPositionChanged = { finalX, finalY ->
                                            obj.posX = finalX
                                            obj.posY = finalY
                                        },
                                        onRotate = {
                                            obj.rotation = (obj.rotation + 15f) % 360f
                                            canvasObjects = canvasObjects.toList()
                                        },
                                        onDelete = {
                                            canvasObjects = canvasObjects.filter { it.id != obj.id }
                                            dbHelper.deleteScrapbookObject(obj.id)
                                            dbHelper.deleteJournalPhoto(obj.id)
                                            if (selectedObjectId == obj.id) selectedObjectId = null
                                        },
                                        onResize = {
                                            obj.width = (obj.width + 25f).let { if (it > 300f) 100f else it }
                                            obj.height = (obj.height + 25f).let { if (it > 300f) 100f else it }
                                            canvasObjects = canvasObjects.toList()
                                        },
                                        onLayerChange = {
                                            obj.layerOrder += 1
                                            canvasObjects = canvasObjects.toList()
                                        },
                                        onDuplicate = {
                                            val dupObj = ScrapbookObject(
                                                id = UUID.randomUUID().toString(),
                                                type = obj.type,
                                                content = obj.content,
                                                posX = obj.posX + 20f,
                                                posY = obj.posY + 20f,
                                                width = obj.width,
                                                height = obj.height,
                                                rotation = obj.rotation,
                                                layerOrder = canvasObjects.size,
                                                textStyle = obj.textStyle,
                                                pageNumber = obj.pageNumber
                                            )
                                            canvasObjects = canvasObjects + dupObj
                                            selectedObjectId = dupObj.id
                                            Toast.makeText(context, "Duplicated", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        when (obj.type) {
                                            ScrapbookObjectType.PHOTO -> {
                                                VintagePostageStampPhotoWidget(
                                                    photoUri = obj.content,
                                                    caption = title.ifBlank { "Postage Stamp" },
                                                    timestamp = System.currentTimeMillis(),
                                                    isSelected = isSel
                                                )
                                            }
                                            ScrapbookObjectType.TEXT -> {
                                                val parsedColor = try {
                                                    Color((obj.textStyle ?: "#14213D").toColorInt())
                                                } catch (e: Exception) {
                                                    if (isDarkBackground) Color.White else Color(0xFF14213D)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .then(
                                                            if (isSel) Modifier.border(1.5.dp, AppColors.ElectricBlue, RoundedCornerShape(6.dp)) else Modifier
                                                        )
                                                        .padding(6.dp)
                                                ) {
                                                    if (obj.content.isEmpty()) {
                                                        Text(
                                                            text = if (obj.pageNumber == 1) "Write your thoughts directly here on the notebook paper..." else "Write thoughts on Page ${obj.pageNumber}...",
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontStyle = FontStyle.Italic,
                                                                fontWeight = FontWeight.Normal,
                                                                color = labelTextColor.copy(alpha = 0.5f),
                                                                lineHeight = 22.sp
                                                            ),
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = obj.content,
                                                        onValueChange = { newText ->
                                                            obj.content = newText
                                                            canvasObjects = canvasObjects.toList()
                                                        },
                                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                            fontStyle = FontStyle.Normal,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isDarkBackground) Color.White else parsedColor,
                                                            lineHeight = 22.sp
                                                        ),
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            ScrapbookObjectType.STICKER -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .then(if (isSel) Modifier.border(2.dp, AppColors.ElectricBlue, RoundedCornerShape(8.dp)) else Modifier),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = obj.content,
                                                        fontSize = (obj.width * 0.35f).sp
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

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (isVanGogh) {
        StarryNightBackground(showUpperWave = false) {
            mainEditorContent()
        }
    } else {
        mainEditorContent()
    }

    // Modal 1: Photo Source Dialog (Camera / Gallery)
    if (showPhotoSourceModal) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceModal = false },
            title = { Text("Add Stamp Photo to Notebook", fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            showPhotoSourceModal = false
                            launchCamera()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Photo (Camera)", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            showPhotoSourceModal = false
                            galleryLauncher.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = AppColors.DeepSapphire)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose from Gallery", color = AppColors.DeepSapphire, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoSourceModal = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    // Modal 2: Text Snippet Dialog
    if (showTextModal) {
        AlertDialog(
            onDismissRequest = { showTextModal = false },
            title = { Text(if (editingTextObjId == null) "Add Text to Notebook" else "Edit Text Snippet", fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textSnippetInput,
                        onValueChange = { textSnippetInput = it },
                        label = { Text("Write handwritten note or caption...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 3
                    )

                    Text("Ink Color:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "#14213D" to "Navy",
                            "#D97706" to "Gold",
                            "#DC2626" to "Crimson",
                            "#1D4ED8" to "Blue",
                            "#059669" to "Emerald"
                        ).forEach { (hex, name) ->
                            val colorVal = Color(hex.toColorInt())
                            val isSel = selectedTextColor == hex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colorVal)
                                    .then(if (isSel) Modifier.border(3.dp, AppColors.ElectricBlue, CircleShape) else Modifier)
                                    .clickable { selectedTextColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (textSnippetInput.isNotBlank()) {
                            if (editingTextObjId != null) {
                                canvasObjects.find { it.id == editingTextObjId }?.let { obj ->
                                    obj.content = textSnippetInput
                                    obj.textStyle = selectedTextColor
                                }
                                canvasObjects = canvasObjects.toList()
                                Toast.makeText(context, "Text snippet updated", Toast.LENGTH_SHORT).show()
                            } else {
                                val textObj = ScrapbookObject(
                                    id = UUID.randomUUID().toString(),
                                    type = ScrapbookObjectType.TEXT,
                                    content = textSnippetInput,
                                    posX = 30f,
                                    posY = 150f,
                                    width = 180f,
                                    height = 75f,
                                    rotation = 0f,
                                    layerOrder = canvasObjects.size,
                                    textStyle = selectedTextColor,
                                    pageNumber = currentPage
                                )
                                canvasObjects = canvasObjects + textObj
                                selectedObjectId = textObj.id
                                Toast.makeText(context, "Text snippet added to notebook", Toast.LENGTH_SHORT).show()
                            }
                            textSnippetInput = ""
                            editingTextObjId = null
                            showTextModal = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Save Text", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextModal = false }) { Text("Cancel") }
            }
        )
    }

    // Modal 3: Scrapbook Sticker Selection Panel
    if (showStickerModal) {
        val stickers = listOf(
            "⭐ Star", "🌟 Golden Star", "✨ Magic Sparks", "🌙 Moon", "☀️ Sun", "💎 Gem",
            "❤️ Heart", "💖 Sparkle Heart", "🎀 Ribbon", "💌 Letter", "💕 Love", "🌹 Rose",
            "🌸 Cherry Blossom", "🌺 Hibiscus", "🌿 Leaf", "🍀 Clover", "🌻 Sunflower", "🐚 Seashell",
            "🏷️ Vintage Label", "📌 Push Pin", "🎗️ Washi Tape", "✈️ Travel Stamp", "📷 Camera", "☕ Coffee Cup"
        )
        AlertDialog(
            onDismissRequest = { showStickerModal = false },
            title = { Text("Select Scrapbook Sticker", fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stickers) { stickerStr ->
                            val emojiSymbol = stickerStr.split(" ").firstOrNull() ?: stickerStr
                            OutlinedButton(
                                onClick = {
                                    val stickerObj = ScrapbookObject(
                                        id = UUID.randomUUID().toString(),
                                        type = ScrapbookObjectType.STICKER,
                                        content = emojiSymbol,
                                        posX = 40f,
                                        posY = 160f,
                                        width = 90f,
                                        height = 90f,
                                        rotation = 0f,
                                        layerOrder = canvasObjects.size,
                                        pageNumber = currentPage
                                    )
                                    canvasObjects = canvasObjects + stickerObj
                                    selectedObjectId = stickerObj.id
                                    showStickerModal = false
                                    Toast.makeText(context, "Sticker added to notebook", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stickerStr, fontSize = 12.sp, color = AppColors.DeepSapphire, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStickerModal = false }) { Text("Close") }
            }
        )
    }

    // Modal 4: Notebook Layout Dialog
    if (showLayoutModal) {
        AlertDialog(
            onDismissRequest = { showLayoutModal = false },
            title = { Text("Scrapbook Layout Presets", fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Freeform Scrapbook" to "Place photos and stickers anywhere freely",
                        "Photo Collage" to "Auto-arrange photos in a staggered grid layout",
                        "Side-by-Side Stamps" to "Align photos horizontally across the page",
                        "Central Focus" to "Center primary photo with text snippet below"
                    ).forEach { (layoutTitle, desc) ->
                        OutlinedButton(
                            onClick = {
                                when (layoutTitle) {
                                    "Photo Collage" -> {
                                        canvasObjects.forEachIndexed { idx, obj ->
                                            obj.posX = (idx % 2) * 160f + 15f
                                            obj.posY = (idx / 2) * 190f + 120f
                                            obj.rotation = if (idx % 2 == 0) -2f else 3f
                                        }
                                        canvasObjects = canvasObjects.toList()
                                    }
                                    "Side-by-Side Stamps" -> {
                                        canvasObjects.forEachIndexed { idx, obj ->
                                            obj.posX = (idx * 150f) % 450f + 10f
                                            obj.posY = 140f
                                            obj.rotation = 0f
                                        }
                                        canvasObjects = canvasObjects.toList()
                                    }
                                }
                                showLayoutModal = false
                                Toast.makeText(context, "Layout '$layoutTitle' applied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(layoutTitle, fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire)
                                Text(desc, style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLayoutModal = false }) { Text("Close") }
            }
        )
    }

    // Modal 5: Visual Notebook Background Selector
    if (showBackgroundModal) {
        val bgOptions = listOf(
            "Classic Notebook" to "Warm ivory paper with red margin and soft ruling lines",
            "Vintage Paper" to "Aged parchment tone with sepia vintage border lines",
            "Lined Notebook" to "Clean cream lined notebook paper with blue ruling",
            "Dotted Paper" to "Minimalist dot-grid paper for structured journaling",
            "Sapphire Scrapbook" to "Deep midnight sapphire paper with gold star ruling",
            "Plain Cream Paper" to "Clean warm ivory paper with no lines"
        )

        AlertDialog(
            onDismissRequest = { showBackgroundModal = false },
            title = { Text("Select Notebook Background Style", fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bgOptions.forEach { (styleName, desc) ->
                        val isSelected = activePaperStyle == styleName
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activePaperStyle = styleName
                                    showBackgroundModal = false
                                    Toast.makeText(context, "Background set to $styleName", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(10.dp),
                            border = if (isSelected) BorderStroke(2.dp, AppColors.ElectricBlue) else BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) AppColors.ElectricBlue.copy(alpha = 0.1f) else Color.White
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        activePaperStyle = styleName
                                        showBackgroundModal = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = AppColors.ElectricBlue)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(styleName, fontWeight = FontWeight.Bold, color = AppColors.DeepSapphire)
                                    Text(desc, style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackgroundModal = false }) { Text("Close") }
            }
        )
    }
}
}
