package com.example.starlightblue.screens.alarms

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starlightblue.database.DatabaseHelper
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.example.starlightblue.models.AlarmItem
import com.example.starlightblue.models.TimerItem
import com.example.starlightblue.services.AlarmService
import com.example.starlightblue.theme.AppColors
import kotlinx.coroutines.delay
import java.util.*

object TimerPreviewAudioController {
    private var previewRingtone: android.media.Ringtone? = null
    private var isPlayingPreview = false

    fun playPreview(context: Context, soundType: String, vibrate: Boolean) {
        if (isPlayingPreview) {
            stopPreview(context)
        }
        try {
            isPlayingPreview = true
            if (soundType != "Silent") {
                val alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                previewRingtone = RingtoneManager.getRingtone(context, alert)
                previewRingtone?.play()
            }
            if (vibrate) {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(800)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isPlayingPreview = false
        }
    }

    fun stopPreview(context: Context) {
        try {
            previewRingtone?.stop()
            previewRingtone = null
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isPlayingPreview = false
        }
    }

    fun isPlaying(): Boolean = isPlayingPreview
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(initialTab: Int = 0) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val alarmService = remember { AlarmService(context) }

    var selectedTab by remember { mutableIntStateOf(initialTab) } // 0: Alarms, 1: Timer, 2: Stopwatch
    var alarms by remember { mutableStateOf(listOf<AlarmItem>()) }

    var showAddDialog by remember { mutableStateOf(false) }
    var alarmToEdit by remember { mutableStateOf<AlarmItem?>(null) }

    fun loadAlarms() {
        alarms = dbHelper.getAllAlarms()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadAlarms()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alarms & Timers", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        alarmToEdit = null
                        showAddDialog = true
                    },
                    containerColor = AppColors.ElectricBlue,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Alarm")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = AppColors.ElectricBlue
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Alarms") },
                    icon = { Icon(Icons.Rounded.Alarm, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Timer") },
                    icon = { Icon(Icons.Rounded.HourglassEmpty, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Stopwatch") },
                    icon = { Icon(Icons.Rounded.Timer, contentDescription = null) }
                )
            }

            when (selectedTab) {
                0 -> AlarmsTabContent(
                    alarms = alarms,
                    onToggle = { alarm ->
                        val updated = alarm.copy(isEnabled = !alarm.isEnabled)
                        dbHelper.updateAlarm(updated)
                        alarmService.scheduleAlarm(updated)
                        loadAlarms()
                    },
                    onEdit = { alarm ->
                        alarmToEdit = alarm
                        showAddDialog = true
                    },
                    onDelete = { alarm ->
                        dbHelper.deleteAlarm(alarm.id)
                        alarmService.cancelAlarm(alarm.id)
                        loadAlarms()
                        Toast.makeText(context, "Alarm deleted", Toast.LENGTH_SHORT).show()
                    }
                )
                1 -> TimerTabContent()
                2 -> StopwatchTabContent()
            }
        }
    }

    if (showAddDialog) {
        AlarmDialog(
            alarm = alarmToEdit,
            onDismiss = { showAddDialog = false },
            onSave = { newAlarm ->
                dbHelper.insertAlarm(newAlarm)
                alarmService.scheduleAlarm(newAlarm)
                loadAlarms()
                showAddDialog = false
                Toast.makeText(context, "Alarm saved & scheduled", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

fun calculateAlarmMillis(hour: Int, minute: Int): Long {
    val now = Calendar.getInstance()
    val target = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (target.timeInMillis <= now.timeInMillis) {
        target.add(Calendar.DAY_OF_YEAR, 1)
    }
    return target.timeInMillis
}

fun formatCountdown(targetMillis: Long, isEnabled: Boolean): String {
    if (!isEnabled) return "Alarm Off"
    val diff = targetMillis - System.currentTimeMillis()
    if (diff <= 0) return "Alarm is due now"
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        days > 0 -> "Alarm in ${days}d ${hours % 24}h"
        hours > 0 -> "Alarm in ${hours}h ${minutes % 60}m"
        minutes > 0 -> "Alarm in ${minutes}m"
        else -> "Alarm in ${seconds}s"
    }
}

@Composable
fun AlarmsTabContent(
    alarms: List<AlarmItem>,
    onToggle: (AlarmItem) -> Unit,
    onEdit: (AlarmItem) -> Unit,
    onDelete: (AlarmItem) -> Unit
) {
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowTick = System.currentTimeMillis()
        }
    }

    if (alarms.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AlarmOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                Text("No Alarms Set", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Text("Tap the + button to create a new alarm.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), textAlign = TextAlign.Center)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            items(alarms) { alarm ->
                val targetMillis = remember(alarm.hour, alarm.minute, nowTick) { calculateAlarmMillis(alarm.hour, alarm.minute) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable { onEdit(alarm) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (alarm.isEnabled) AppColors.DeepSapphire
                        else AppColors.LightSapphire
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val formattedTime = formatTime12Hour(alarm.hour, alarm.minute)

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formattedTime.first,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.isEnabled) Color.White else Color.White.copy(alpha = 0.65f),
                                        fontSize = 34.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = formattedTime.second,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.isEnabled) AppColors.StarGold else Color.White.copy(alpha = 0.65f),
                                        fontSize = 16.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    maxLines = 1
                                )
                            }
                            if (!alarm.label.isNullOrBlank()) {
                                Text(
                                    text = alarm.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (alarm.isEnabled) Color.White else Color.White.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatCountdown(targetMillis, alarm.isEnabled),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (alarm.isEnabled) AppColors.SkyBlue else Color.White.copy(alpha = 0.6f),
                                maxLines = 1
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(
                                checked = alarm.isEnabled,
                                onCheckedChange = { onToggle(alarm) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppColors.ElectricBlue)
                            )
                            IconButton(onClick = { onDelete(alarm) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Alarm", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatTime12Hour(hour: Int, minute: Int): Pair<String, String> {
    val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
    val amPm = if (hour >= 12) "PM" else "AM"
    val minStr = if (minute < 10) "0$minute" else "$minute"
    return Pair("$h:$minStr", amPm)
}

fun formatDays(daysJson: String?): String {
    if (daysJson.isNullOrBlank() || daysJson == "[]") return "Once"
    if (daysJson.contains("1") && daysJson.contains("2") && daysJson.contains("3") && daysJson.contains("4") && daysJson.contains("5")) {
        return "Mon - Fri"
    }
    return "Custom days"
    }

@Composable
fun VerticalNumberPicker(
    range: List<Int>,
    selectedValue: Int,
    onValueSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    format: (Int) -> String = { String.format(Locale.ROOT, "%02d", it) }
) {
    val itemHeight = 36.dp
    val visibleItemsCount = 5
    val coroutineScope = rememberCoroutineScope()

    val initialIdx = remember(selectedValue) {
        val idx = range.indexOf(selectedValue)
        if (idx >= 0) idx else 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Calculate viewport center item and update selectedValue automatically as user scrolls
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val centeredItem = layoutInfo.visibleItemsInfo.minByOrNull { item ->
                val itemCenter = item.offset + (item.size / 2)
                kotlin.math.abs(itemCenter - viewportCenter)
            }
            centeredItem?.index
        }
        .distinctUntilChanged()
        .collect { centerIndex ->
            if (centerIndex != null && centerIndex in range.indices) {
                val centerValue = range[centerIndex]
                if (centerValue != selectedValue) {
                    onValueSelected(centerValue)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .height(itemHeight * visibleItemsCount)
            .width(85.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top/bottom divider lines for visual center line reference (no blue boxes)
        HorizontalDivider(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-itemHeight / 2))
                .fillMaxWidth(0.7f),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
            thickness = 1.dp
        )
        HorizontalDivider(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (itemHeight / 2))
                .fillMaxWidth(0.7f),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
            thickness = 1.dp
        )

        LazyColumn(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(range) { index, value ->
                val isSelected = value == selectedValue
                Box(
                    modifier = Modifier
                        .height(itemHeight)
                        .fillMaxWidth()
                        .clickable {
                            onValueSelected(value)
                            coroutineScope.launch {
                                listState.animateScrollToItem(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = format(value),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = if (isSelected) 24.sp else 16.sp
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
fun AlarmDialog(
    alarm: AlarmItem?,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    val initialH24 = alarm?.hour ?: 7
    val initialM24 = alarm?.minute ?: 30

    var isPm by remember { mutableStateOf(initialH24 >= 12) }
    var selectedHour12 by remember { mutableIntStateOf(if (initialH24 == 0) 12 else if (initialH24 > 12) initialH24 - 12 else initialH24) }
    var selectedMinute by remember { mutableIntStateOf(initialM24) }

    var label by remember { mutableStateOf(alarm?.label ?: "") }
    var vibrate by remember { mutableStateOf(alarm?.vibrate ?: true) }
    var ringtoneUri by remember { mutableStateOf(alarm?.ringtoneUri) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    sourceUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                ringtoneUri = sourceUri.toString()
                Toast.makeText(context, "Custom music imported successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                ringtoneUri = sourceUri.toString()
                Toast.makeText(context, "Audio file selected", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (alarm == null) "Add Alarm" else "Edit Alarm", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            val currentAmPm = if (isPm) "PM" else "AM"
            val timeHeaderStr = String.format(Locale.ROOT, "%02d:%02d %s", selectedHour12, selectedMinute, currentAmPm)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Formatted Time Preview Header to prevent any overlap
                Text(
                    text = timeHeaderStr,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Vertical Scrolling Time Pickers for Hours & Minutes (positioned safely lower)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("HOUR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Spacer(modifier = Modifier.height(6.dp))
                        VerticalNumberPicker(
                            range = (1..12).toList(),
                            selectedValue = selectedHour12,
                            onValueSelected = { selectedHour12 = it }
                        )
                    }

                    Text(
                        ":",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MINUTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Spacer(modifier = Modifier.height(6.dp))
                        VerticalNumberPicker(
                            range = (0..59).toList(),
                            selectedValue = selectedMinute,
                            onValueSelected = { selectedMinute = it }
                        )
                    }
                }

                // AM / PM Toggle Row
                Row(
                    modifier = Modifier
                        .width(180.dp)
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { isPm = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isPm) AppColors.ElectricBlue else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
                    ) {
                        Text("AM", fontWeight = FontWeight.Bold, color = if (!isPm) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = { isPm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPm) AppColors.ElectricBlue else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                    ) {
                        Text("PM", fontWeight = FontWeight.Bold, color = if (isPm) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm Label (e.g. Morning Workout)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Sound & Import section
                var soundExpanded by remember { mutableStateOf(false) }
                val soundDisplayName = when {
                    ringtoneUri.isNullOrBlank() -> "Default Starlight Sound"
                    ringtoneUri!!.startsWith("content://") -> "Custom Imported Music"
                    else -> ringtoneUri!!
                }

                Box {
                    OutlinedButton(
                        onClick = { soundExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sound: $soundDisplayName")
                    }
                    DropdownMenu(expanded = soundExpanded, onDismissRequest = { soundExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Default Starlight Sound") },
                            onClick = { ringtoneUri = null; soundExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Digital Beep") },
                            onClick = { ringtoneUri = "Digital Beep"; soundExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Gentle Chime") },
                            onClick = { ringtoneUri = "Gentle Chime"; soundExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Classic Alarm") },
                            onClick = { ringtoneUri = "Classic Alarm"; soundExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Import from Phone...") },
                            onClick = {
                                soundExpanded = false
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            }
                        )
                    }
                }

                if (!ringtoneUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { ringtoneUri = null },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.ErrorRed)
                    ) {
                        Text("Remove Custom Sound")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrate", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalHour24 = when {
                        isPm && selectedHour12 == 12 -> 12
                        isPm && selectedHour12 < 12 -> selectedHour12 + 12
                        !isPm && selectedHour12 == 12 -> 0
                        else -> selectedHour12
                    }
                    val id = alarm?.id ?: UUID.randomUUID().toString()
                    val timeStr = String.format(Locale.ROOT, "%02d:%02d %s", selectedHour12, selectedMinute, if (isPm) "PM" else "AM")
                    val newAlarm = AlarmItem(
                        id = id,
                        time = timeStr,
                        hour = finalHour24,
                        minute = selectedMinute,
                        label = label.ifBlank { "Alarm" },
                        isEnabled = true,
                        daysOfWeek = "[1,2,3,4,5]",
                        ringtoneUri = ringtoneUri,
                        vibrate = vibrate
                    )
                    onSave(newAlarm)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private var activeTimerRingtone: android.media.Ringtone? = null

fun playTimerSoundAndVibrate(context: Context, soundType: String, vibrate: Boolean) {
    try {
        if (soundType != "Silent") {
            val alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            activeTimerRingtone = RingtoneManager.getRingtone(context, alert)
            activeTimerRingtone?.play()
        }
        if (vibrate) {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 500, 500), 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500, 500), 0)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun stopTimerSoundAndVibrate(context: Context) {
    try {
        activeTimerRingtone?.stop()
        activeTimerRingtone = null
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        vibrator?.cancel()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Composable
fun TimerTabContent() {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }

    var customTimers by remember { mutableStateOf(listOf<TimerItem>()) }
    var remainingSeconds by remember { mutableIntStateOf(300) }
    var totalDurationSeconds by remember { mutableIntStateOf(300) }
    var isRunning by remember { mutableStateOf(false) }
    var timerFinished by remember { mutableStateOf(false) }
    var activeSoundType by remember { mutableStateOf("Default") }
    var activeVibration by remember { mutableStateOf(true) }

    var showAddTimerDialog by remember { mutableStateOf(false) }

    fun loadCustomTimers() {
        customTimers = dbHelper.getAllTimers()
    }

    LaunchedEffect(Unit) {
        loadCustomTimers()
    }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isRunning = false
                timerFinished = true
                playTimerSoundAndVibrate(context, activeSoundType, activeVibration)
            }
        }
    }

    val displayHours = remainingSeconds / 3600
    val displayMin = (remainingSeconds % 3600) / 60
    val displaySec = remainingSeconds % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Active Countdown Display
        Box(
            modifier = Modifier
                .size(230.dp)
                .clip(CircleShape)
                .background(AppColors.DeepSapphire),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (displayHours > 0) String.format(Locale.ROOT, "%02d:%02d:%02d", displayHours, displayMin, displaySec)
                    else String.format(Locale.ROOT, "%02d:%02d", displayMin, displaySec),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 40.sp),
                    color = AppColors.PureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Remaining", style = MaterialTheme.typography.bodyMedium, color = AppColors.StarlightBlue)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Controls
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = {
                    if (remainingSeconds > 0) {
                        isRunning = !isRunning
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) AppColors.ErrorRed else AppColors.ElectricBlue),
                modifier = Modifier.width(130.dp)
            ) {
                Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRunning) "Pause" else "Start")
            }

            OutlinedButton(
                onClick = {
                    isRunning = false
                    timerFinished = false
                    stopTimerSoundAndVibrate(context)
                    remainingSeconds = totalDurationSeconds
                },
                modifier = Modifier.width(130.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Presets & Quick Selectors
        Text("Quick Presets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.align(Alignment.Start))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf(1 to "1m", 5 to "5m", 10 to "10m", 15 to "15m", 25 to "25m", 30 to "30m", 45 to "45m", 60 to "60m")
            presets.forEach { (mins, label) ->
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        timerFinished = false
                        stopTimerSoundAndVibrate(context)
                        totalDurationSeconds = mins * 60
                        remainingSeconds = totalDurationSeconds
                    }
                ) {
                    Text(label)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Custom Timers Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("My Custom Timers", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            TextButton(onClick = { showAddTimerDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Timer")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (customTimers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No custom timers saved yet.\nTap 'Add Timer' to create one.", style = MaterialTheme.typography.bodyMedium, color = AppColors.IceBlue.copy(alpha = 0.6f), textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                customTimers.forEach { timer ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isRunning = false
                                timerFinished = false
                                stopTimerSoundAndVibrate(context)
                                totalDurationSeconds = timer.hours * 3600 + timer.minutes * 60 + timer.seconds
                                remainingSeconds = totalDurationSeconds
                                activeSoundType = timer.soundType
                                activeVibration = timer.vibrationEnabled
                                Toast.makeText(context, "Loaded '${timer.timerName}'", Toast.LENGTH_SHORT).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(timer.timerName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.PureWhite))
                                Text(
                                    String.format(Locale.ROOT, "%02d:%02d:%02d", timer.hours, timer.minutes, timer.seconds),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AppColors.StarlightBlue
                                )
                            }
                            IconButton(onClick = {
                                dbHelper.deleteTimer(timer.id)
                                loadCustomTimers()
                                Toast.makeText(context, "Timer deleted", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AppColors.ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (timerFinished) {
        AlertDialog(
            onDismissRequest = {
                timerFinished = false
                stopTimerSoundAndVibrate(context)
            },
            title = { Text("Timer Finished!", fontWeight = FontWeight.Bold) },
            text = { Text("Your countdown timer has reached zero.") },
            confirmButton = {
                Button(
                    onClick = {
                        timerFinished = false
                        stopTimerSoundAndVibrate(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Stop")
                }
            }
        )
    }

    if (showAddTimerDialog) {
        AddCustomTimerDialog(
            onDismiss = { showAddTimerDialog = false },
            onSave = { newTimer: TimerItem ->
                dbHelper.insertTimer(newTimer)
                loadCustomTimers()
                showAddTimerDialog = false
                Toast.makeText(context, "Custom timer saved", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun AddCustomTimerDialog(
    onDismiss: () -> Unit,
    onSave: (TimerItem) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var hoursStr by remember { mutableStateOf("0") }
    var minsStr by remember { mutableStateOf("5") }
    var secsStr by remember { mutableStateOf("0") }
    var soundType by remember { mutableStateOf("Default") }
    var vibrationEnabled by remember { mutableStateOf(true) }

    var soundExpanded by remember { mutableStateOf(false) }
    var isPreviewing by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            TimerPreviewAudioController.stopPreview(context)
        }
    }

    LaunchedEffect(soundType) {
        if (isPreviewing) {
            TimerPreviewAudioController.stopPreview(context)
            isPreviewing = false
        }
    }

    AlertDialog(
        onDismissRequest = {
            TimerPreviewAudioController.stopPreview(context)
            onDismiss()
        },
        title = { Text("Create Custom Timer", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Timer Name (e.g. Study Session)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hoursStr,
                        onValueChange = { hoursStr = it },
                        label = { Text("Hours") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = { minsStr = it },
                        label = { Text("Mins") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = secsStr,
                        onValueChange = { secsStr = it },
                        label = { Text("Secs") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                // Sound selection
                Box {
                    OutlinedButton(onClick = { soundExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sound: $soundType")
                    }
                    DropdownMenu(expanded = soundExpanded, onDismissRequest = { soundExpanded = false }) {
                        listOf("Default", "Digital Beep", "Gentle Chime", "Classic Alarm", "Silent").forEach { sound ->
                            DropdownMenuItem(text = { Text(sound) }, onClick = { soundType = sound; soundExpanded = false })
                        }
                    }
                }

                if (!isPreviewing) {
                    OutlinedButton(
                        onClick = {
                            if (!TimerPreviewAudioController.isPlaying()) {
                                isPreviewing = true
                                TimerPreviewAudioController.playPreview(context, soundType, vibrationEnabled)
                                Toast.makeText(context, "Playing preview once...", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Preview Sound")
                    }
                } else {
                    Button(
                        onClick = {
                            TimerPreviewAudioController.stopPreview(context)
                            isPreviewing = false
                            Toast.makeText(context, "Preview stopped", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop Preview (Playing...)")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibration", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vibrationEnabled, onCheckedChange = { vibrationEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    TimerPreviewAudioController.stopPreview(context)
                    val h = hoursStr.toIntOrNull() ?: 0
                    val m = minsStr.toIntOrNull() ?: 0
                    val s = secsStr.toIntOrNull() ?: 0
                    if (name.isBlank()) {
                        Toast.makeText(context, "Please enter a timer name", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (h == 0 && m == 0 && s == 0) {
                        Toast.makeText(context, "Timer duration cannot be zero", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val now = System.currentTimeMillis()
                    val newTimer = TimerItem(
                        id = UUID.randomUUID().toString(),
                        timerName = name,
                        hours = h,
                        minutes = m,
                        seconds = s,
                        soundType = soundType,
                        vibrationEnabled = vibrationEnabled,
                        createdAt = now,
                        updatedAt = now
                    )
                    onSave(newTimer)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
            ) {
                Text("Save Timer")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                TimerPreviewAudioController.stopPreview(context)
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun StopwatchTabContent() {
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var laps by remember { mutableStateOf(listOf<String>()) }

    LaunchedEffect(isRunning) {
        val startTime = System.currentTimeMillis() - elapsedMillis
        while (isRunning) {
            elapsedMillis = System.currentTimeMillis() - startTime
            delay(10L)
        }
    }

    val totalSeconds = (elapsedMillis / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val millis = ((elapsedMillis % 1000) / 10).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, millis),
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
            color = AppColors.ElectricBlue
        )
        Text("Stopwatch", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(32.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = { isRunning = !isRunning },
                colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) AppColors.ErrorRed else AppColors.ElectricBlue),
                modifier = Modifier.width(130.dp)
            ) {
                Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRunning) "Pause" else "Start")
            }

            OutlinedButton(
                onClick = {
                    if (isRunning) {
                        val lapStr = String.format(Locale.ROOT, "Lap %d: %02d:%02d.%02d", laps.size + 1, minutes, seconds, millis)
                        laps = listOf(lapStr) + laps
                    } else {
                        elapsedMillis = 0L
                        laps = emptyList()
                    }
                },
                modifier = Modifier.width(130.dp)
            ) {
                Icon(if (isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRunning) "Lap" else "Reset")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(laps) { lap ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        Text(text = lap, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
