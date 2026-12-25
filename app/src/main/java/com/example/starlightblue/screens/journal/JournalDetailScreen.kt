package com.example.starlightblue.screens.journal

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.JournalEntryItem
import com.example.starlightblue.models.ScrapbookObjectItem
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.widgets.SpiralNotebookCanvas
import com.example.starlightblue.widgets.VintagePostageStampPhotoWidget
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalDetailScreen(
    entry: JournalEntryItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    var scrapbookObjects by remember(entry.id, entry.updatedAt) {
        mutableStateOf(dbHelper.getScrapbookObjectsForJournal(entry.id))
    }

    val activePaperStyle = entry.backgroundStyle ?: "Classic Notebook"
    val isDarkBackground = activePaperStyle == "Sapphire Scrapbook"
    val notebookTextColor = if (isDarkBackground) Color(0xFFF8FAFC) else Color(0xFF14213D)
    val labelTextColor = if (isDarkBackground) AppColors.StarGold else Color(0xFF475569)

    val dateStr = remember(entry.timestamp) {
        SimpleDateFormat("EEEE, MMMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val updatedStr = remember(entry.updatedAt) {
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(entry.updatedAt))
    }

    val effectiveObjects = remember(scrapbookObjects, entry.content) {
        if (scrapbookObjects.isNotEmpty()) {
            scrapbookObjects
        } else if (entry.content.contains("Page 1:\n") || entry.content.contains("Page 2:\n")) {
            val blocks = entry.content.split("\n\nPage ")
            blocks.mapIndexedNotNull { idx, block ->
                val pNum = idx + 1
                val textStr = if (block.contains(":\n")) block.substringAfter(":\n").trim() else block.trim()
                if (textStr.isNotBlank()) {
                    ScrapbookObjectItem(
                        id = "parsed_${pNum}",
                        journalId = entry.id,
                        type = "TEXT",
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
                } else null
            }
        } else {
            listOf(
                ScrapbookObjectItem(
                    id = "parsed_1",
                    journalId = entry.id,
                    type = "TEXT",
                    content = entry.content,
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

    val totalPages = remember(effectiveObjects) { effectiveObjects.maxOfOrNull { it.pageNumber }?.coerceAtLeast(1) ?: 1 }
    var currentPage by remember { mutableIntStateOf(1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(entry.title, fontWeight = FontWeight.Bold, maxLines = 1, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val updated = entry.copy(isPinned = !entry.isPinned, showOnDashboard = !entry.isPinned)
                        dbHelper.insertJournalEntry(updated)
                        Toast.makeText(context, if (updated.isPinned) "Pinned to Dashboard" else "Unpinned", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = if (entry.isPinned) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = "Pin",
                            tint = if (entry.isPinned) AppColors.StarGold else Color.White
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Edit", tint = Color.White)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = AppColors.ErrorRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.DeepSapphire)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpiralNotebookCanvas(paperStyle = activePaperStyle) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Title & Category Header Row on Notebook Paper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = notebookTextColor
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        if (!entry.category.isNullOrBlank()) {
                            Surface(
                                color = AppColors.ElectricBlue.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = entry.category,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AppColors.ElectricBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Metadata Badges (Date, Mood, Weather, Location)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = labelTextColor
                        )

                        if (!entry.mood.isNullOrBlank() && entry.mood != "None") {
                            Surface(
                                color = if (isDarkBackground) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = entry.mood,
                                    style = MaterialTheme.typography.labelSmall.copy(color = notebookTextColor),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (!entry.weather.isNullOrBlank() && entry.weather != "None") {
                            Surface(
                                color = if (isDarkBackground) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = entry.weather,
                                    style = MaterialTheme.typography.labelSmall.copy(color = notebookTextColor),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!entry.location.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.LocationOn, contentDescription = null, tint = AppColors.ElectricBlue, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = entry.location, style = MaterialTheme.typography.bodySmall, color = notebookTextColor)
                        }
                    }

                    HorizontalDivider(color = labelTextColor.copy(alpha = 0.3f))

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

                        Text(
                            text = "Page $currentPage of $totalPages",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = notebookTextColor)
                        )

                        IconButton(
                            onClick = { if (currentPage < totalPages) currentPage += 1 },
                            enabled = currentPage < totalPages,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next Page",
                                tint = if (currentPage < totalPages) (if (isDarkBackground) Color.White else Color(0xFF14213D)) else Color.Gray.copy(alpha = 0.4f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Render All Saved Scrapbook Objects for Active Page on the Notebook Canvas with Animated Page Turn
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 550.dp)
                            .clipToBounds()
                    ) {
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
                            label = "DetailpageTurn"
                        ) { activePage ->
                            val currentPageObjects = remember(effectiveObjects, activePage) {
                                effectiveObjects.filter { it.pageNumber == activePage }.sortedBy { it.layerOrder }
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                                currentPageObjects.forEach { obj ->
                                    Box(
                                            modifier = Modifier
                                                .offset { IntOffset(obj.posX.roundToInt(), obj.posY.roundToInt()) }
                                                .size(obj.width.dp, obj.height.dp)
                                                .graphicsLayer(rotationZ = obj.rotation)
                                        ) {
                                            when (obj.type.uppercase()) {
                                                "PHOTO" -> {
                                                    VintagePostageStampPhotoWidget(
                                                        photoUri = obj.content,
                                                        caption = entry.title,
                                                        timestamp = entry.timestamp
                                                    )
                                                }
                                                "TEXT" -> {
                                                    val parsedColor = try {
                                                        Color((obj.textStyle ?: "#14213D").toColorInt())
                                                    } catch (e: Exception) {
                                                        if (isDarkBackground) Color.White else Color(0xFF14213D)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(4.dp)
                                                    ) {
                                                        Text(
                                                            text = obj.content,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontStyle = FontStyle.Normal,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (isDarkBackground) Color.White else parsedColor,
                                                                lineHeight = 22.sp
                                                            ),
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                                "STICKER" -> {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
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

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Last updated: $updatedStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = labelTextColor
                    )
                }
            }
        }
    }
}
