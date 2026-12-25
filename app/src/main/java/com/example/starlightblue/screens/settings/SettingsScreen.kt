package com.example.starlightblue.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.services.LocalStorageService
import com.example.starlightblue.theme.AppColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentTheme: String = "vangogh",
    onThemeChanged: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val localStorage = remember { LocalStorageService(context) }

    var masterNotif by remember { mutableStateOf(localStorage.isMasterNotif()) }
    var reminderNotif by remember { mutableStateOf(localStorage.isReminderNotif()) }
    var calendarNotif by remember { mutableStateOf(localStorage.isCalendarNotif()) }
    var alarmNotif by remember { mutableStateOf(localStorage.isAlarmNotif()) }
    var timerNotif by remember { mutableStateOf(localStorage.isTimerNotif()) }
    var soundEnabled by remember { mutableStateOf(localStorage.isSoundEnabled()) }
    var vibrationEnabled by remember { mutableStateOf(localStorage.isVibrationEnabled()) }

    var showOverwriteDialog by remember { mutableStateOf(false) }

    val backupFile = File(context.getExternalFilesDir(null), "starlight_blue_backup.db")
    val lastBackupText = remember(backupFile.exists()) {
        if (backupFile.exists()) {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
            sdf.format(Date(backupFile.lastModified()))
        } else {
            "Never"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Appearance Section
            Text("Appearance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Theme Selection", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Light Theme Preview Card
                        val isLightSelected = currentTheme == "light"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onThemeChanged("light") }
                                .border(
                                    width = if (isLightSelected) 2.dp else 1.dp,
                                    color = if (isLightSelected) Color(0xFF2864C7) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FF))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Light", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF14213D)))
                                    if (isLightSelected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF2864C7), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .background(Color(0xFFFFFFFF), RoundedCornerShape(6.dp))
                                        .border(1.dp, Color(0xFFE3EAF5), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(modifier = Modifier.width(30.dp).height(6.dp).background(Color(0xFF2864C7), RoundedCornerShape(3.dp)))
                                }
                            }
                        }

                        // Starlight Sapphire (Dark Theme) Card
                        val isSapphireSelected = currentTheme != "light"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onThemeChanged("sapphire") }
                                .border(
                                    width = if (isSapphireSelected) 2.dp else 1.dp,
                                    color = if (isSapphireSelected) Color(0xFF0072FF) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B192C))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Dark Theme", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC)))
                                    if (isSapphireSelected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF0072FF), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .background(Color(0xFF1E293B), RoundedCornerShape(6.dp))
                                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(modifier = Modifier.width(30.dp).height(6.dp).background(Color(0xFFFFD700), RoundedCornerShape(3.dp)))
                                }
                            }
                        }
                    }
                }
            }

            // 2. Notifications Section
            Text("Notifications", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Master Notifications", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                            Text("Enable or disable all app notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = masterNotif,
                            onCheckedChange = {
                                masterNotif = it
                                localStorage.setMasterNotif(it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    NotificationToggleItem(title = "Reminders Notifications", subtitle = "Alerts for due tasks and notes", checked = reminderNotif, onCheckedChange = { reminderNotif = it; localStorage.setReminderNotif(it) })
                    NotificationToggleItem(title = "Calendar Notifications", subtitle = "Alerts for upcoming events", checked = calendarNotif, onCheckedChange = { calendarNotif = it; localStorage.setCalendarNotif(it) })
                    NotificationToggleItem(title = "Alarm Notifications", subtitle = "Ring alerts for scheduled alarms", checked = alarmNotif, onCheckedChange = { alarmNotif = it; localStorage.setAlarmNotif(it) })
                    NotificationToggleItem(title = "Timer Notifications", subtitle = "Alerts when countdown timers finish", checked = timerNotif, onCheckedChange = { timerNotif = it; localStorage.setTimerNotif(it) })
                }
            }

            // 3. Sound and Vibration Section
            Text("Sound and Vibration", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Sound", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                            Text("Play sounds for alerts and timers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = {
                                soundEnabled = it
                                localStorage.setSoundEnabled(it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibration", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                            Text("Vibrate device on alerts and reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = vibrationEnabled,
                            onCheckedChange = {
                                vibrationEnabled = it
                                localStorage.setVibrationEnabled(it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // 4. Data and Storage Section
            Text("Data and Storage", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Backup & Export", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                    Text("Last backup: $lastBackupText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

                    OutlinedButton(
                        onClick = {
                            val csvFile = File(context.getExternalFilesDir(null), "transactions_export.csv")
                            val success = dbHelper.exportTransactionsToCsv(csvFile)
                            if (success) {
                                Toast.makeText(context, "Transactions exported to ${csvFile.absolutePath}", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Failed to export CSV", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export Transactions to CSV")
                    }

                    OutlinedButton(
                        onClick = {
                            if (backupFile.exists()) {
                                showOverwriteDialog = true
                            } else {
                                val success = dbHelper.backupDatabase(context, backupFile)
                                if (success) {
                                    Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export Local Backup (SQLite)")
                    }

                    OutlinedButton(
                        onClick = {
                            if (!backupFile.exists()) {
                                Toast.makeText(context, "No backup file found", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            val success = dbHelper.restoreDatabase(context, backupFile)
                            if (success) {
                                Toast.makeText(context, "Database restored successfully. Please restart app.", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Failed to restore database", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restore Database from Backup")
                    }
                }
            }

            // 5. About Starlight Section
            Text("About Starlight", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = "file:///android_asset/images/starlight_logo.png",
                            contentDescription = "Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Starlight",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Version 1.0.0 (Offline Organizer)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Manage finances, schedule events, keep notes, and preserve memories securely offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }

    if (showOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteDialog = false },
            title = { Text("Overwrite Existing Backup?") },
            text = { Text("An existing backup file already exists. Do you want to overwrite it with current database records?") },
            confirmButton = {
                Button(
                    onClick = {
                        val success = dbHelper.backupDatabase(context, backupFile)
                        if (success) {
                            Toast.makeText(context, "Backup overwritten successfully", Toast.LENGTH_SHORT).show()
                        }
                        showOverwriteDialog = false
                    }
                ) {
                    Text("Overwrite")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun NotificationToggleItem(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
        )
    }
}
