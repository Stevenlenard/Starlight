package com.example.starlightblue.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Note
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.*
import com.example.starlightblue.services.LocalStorageService
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.widgets.StarryNightBackground
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper.getInstance(context) }
    val localStorage = remember { LocalStorageService(context) }
    val isVanGogh = remember { localStorage.getThemeMode() == "vangogh" }

    var accounts by remember { mutableStateOf(listOf<Account>()) }
    var transactions by remember { mutableStateOf(listOf<TransactionItem>()) }
    var pinnedEvents by remember { mutableStateOf(listOf<CalendarEventItem>()) }
    var upcomingReminders by remember { mutableStateOf(listOf<ReminderItem>()) }
    var pinnedNotes by remember { mutableStateOf(listOf<NoteItem>()) }
    var pinnedMemories by remember { mutableStateOf(listOf<JournalEntryItem>()) }

    var isPrivate by remember { mutableStateOf(localStorage.isFinancialPrivate()) }
    var showDonateModal by remember { mutableStateOf(false) }

    var currentDateStr by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentDateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun loadData() {
        accounts = dbHelper.getAllAccounts()
        transactions = dbHelper.getAllTransactions()
        pinnedEvents = dbHelper.getPinnedCalendarEvents()
        upcomingReminders = dbHelper.getActiveUpcomingReminders(3)
        pinnedNotes = dbHelper.getPinnedDashboardNotes()
        pinnedMemories = dbHelper.getPinnedJournalEntries()
        currentDateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    val totalBalance = accounts.sumOf { it.balance }
    val monthlyIncome = transactions.filter { it.isIncome }.sumOf { it.amount }
    val monthlyExpense = transactions.filter { !it.isIncome }.sumOf { it.amount }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning, Explorer"
        hour < 17 -> "Good afternoon, Explorer"
        else -> "Good evening, Explorer"
    }

    val dashboardContent: @Composable () -> Unit = {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 140.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.DeepSapphire)
                                .border(1.dp, if (isVanGogh) AppColors.StarGold else Color.Transparent, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = "file:///android_asset/images/starlight_logo.png",
                                contentDescription = "Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Starlight",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVanGogh) Color(0xFFFFD65A) else AppColors.StarlightBlue,
                                    letterSpacing = 1.sp
                                )
                            )
                            Text(
                                text = currentDateStr,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isVanGogh) Color(0xFFFFF0A6) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Donate Button (Clean standalone icon, no border/box)
                        IconButton(
                            onClick = { showDonateModal = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Donate",
                                tint = AppColors.ErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Calendar Action (Clean standalone icon, no border/box)
                        IconButton(
                            onClick = { onNavigate("calendar") },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Calendar",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Settings Action (Clean standalone icon, no border/box)
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Greeting
            item {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }

            // Financial Overview Card with Clean Crescent Moon
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(24.dp)) else Modifier),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Financial Overview",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.IceBlue.copy(alpha = 0.7f))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${accounts.size} active accounts",
                                        style = MaterialTheme.typography.labelMedium.copy(color = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            isPrivate = !isPrivate
                                            localStorage.setFinancialPrivacy(isPrivate)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle Privacy",
                                            tint = if (isVanGogh) AppColors.StarGold else AppColors.IceBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate("money") },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Analytics,
                                            contentDescription = "Analytics",
                                            tint = if (isVanGogh) AppColors.StarGold else AppColors.IceBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            val displayBalance = remember(isPrivate, totalBalance) {
                                if (isPrivate) "••••••••" else String.format(Locale.getDefault(), "₱%,.2f", totalBalance)
                            }
                            val displayIncome = remember(isPrivate, monthlyIncome) {
                                if (isPrivate) "••••••" else String.format(Locale.getDefault(), "+₱%,.2f", monthlyIncome)
                            }
                            val displayExpense = remember(isPrivate, monthlyExpense) {
                                if (isPrivate) "••••••" else String.format(Locale.getDefault(), "-₱%,.2f", monthlyExpense)
                            }

                            Text(
                                text = displayBalance,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.PureWhite
                                )
                            )

                            HorizontalDivider(color = AppColors.LightSapphire.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OverviewMetricItem(
                                    title = "Income",
                                    amount = displayIncome,
                                    color = AppColors.SuccessGreen,
                                    icon = Icons.Rounded.ArrowUpward
                                )
                                OverviewMetricItem(
                                    title = "Expenses",
                                    amount = displayExpense,
                                    color = AppColors.ErrorRed,
                                    icon = Icons.Rounded.ArrowDownward
                                )
                            }
                        }
                    }
                }
            }

            // Bank Account Preview
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Accounts (${accounts.size})",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.onBackground
                        )
                    )
                    TextButton(
                        onClick = { onNavigate("money") },
                        modifier = Modifier
                            .then(if (isVanGogh) Modifier.background(AppColors.DeepSapphire, RoundedCornerShape(16.dp)).border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier)
                    ) {
                        Text("View All", color = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue)
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire.copy(alpha = 0.9f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No bank accounts yet",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            OutlinedButton(
                                onClick = { onNavigate("money") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue)
                            ) {
                                Text("Add Account")
                            }
                        }
                    }
                }
            } else {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(accounts) { account ->
                            Card(
                                modifier = Modifier
                                    .width(180.dp)
                                    .clickable { onNavigate("money") }
                                    .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire)
                            ) {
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
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalance,
                                            contentDescription = null,
                                            tint = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = account.type,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AppColors.IceBlue.copy(alpha = 0.7f)
                                        )
                                    }
                                    Text(
                                        text = account.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "₱${String.format(Locale.ROOT, "%.2f", account.balance)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val actions = listOf(
                        Triple("Transaction", Icons.Rounded.ReceiptLong, "money_transactions"),
                        Triple("Account", Icons.Rounded.AccountBalanceWallet, "money"),
                        Triple("Note", Icons.AutoMirrored.Rounded.Note, "notes"),
                        Triple("Reminder", Icons.Rounded.Notifications, "reminders"),
                        Triple("Alarm", Icons.Rounded.Alarm, "alarms"),
                        Triple("Timer", Icons.Rounded.HourglassEmpty, "timer")
                    )

                    actions.chunked(3).forEach { rowActions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowActions.forEach { (label, icon, route) ->
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onNavigate(route) }
                                        .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.ElectricBlue.copy(alpha = 0.2f))
                                                .border(1.dp, if (isVanGogh) AppColors.StarGold else Color.Transparent, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowActions.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Pinned Calendar Events
            if (pinnedEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "Pinned Calendar Events",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(pinnedEvents) { event ->
                    val eventDateStr = remember(event.startTime) {
                        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(event.startTime))
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("calendar") }
                            .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(event.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(eventDateStr, style = MaterialTheme.typography.bodySmall, color = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue)
                            }
                        }
                    }
                }
            }

            // Upcoming Reminders
            if (upcomingReminders.isNotEmpty()) {
                item {
                    Text(
                        text = "Upcoming Reminders",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(upcomingReminders) { reminder ->
                    val reminderDueStr = remember(reminder.dueTime) {
                        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(reminder.dueTime))
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("reminders") }
                            .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Due: $reminderDueStr", style = MaterialTheme.typography.bodySmall, color = if (isVanGogh) AppColors.StarGold else AppColors.StarlightBlue)
                            }
                            Badge(containerColor = if (reminder.priority == "HIGH") Color(0xFFEF5350) else AppColors.ElectricBlue) {
                                Text(reminder.priority, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }

            // Pinned Notes
            if (pinnedNotes.isNotEmpty()) {
                item {
                    Text(
                        text = "Pinned Notes",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isVanGogh) AppColors.MidnightNavy else MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(pinnedNotes) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("notes") }
                            .then(if (isVanGogh) Modifier.border(1.dp, AppColors.StarGold, RoundedCornerShape(16.dp)) else Modifier),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppColors.DeepSapphire)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(note.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White), maxLines = 1)
                                Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = if (isVanGogh) AppColors.StarGold else AppColors.ElectricBlue, modifier = Modifier.size(16.dp))
                            }
                            Text(note.content, style = MaterialTheme.typography.bodySmall, color = AppColors.IceBlue.copy(alpha = 0.8f), maxLines = 2)
                        }
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (isVanGogh) {
            StarryNightBackground(showUpperWave = true) {
                dashboardContent()
            }
        } else {
            dashboardContent()
        }
    }

    if (showDonateModal) {
        AlertDialog(
            onDismissRequest = { showDonateModal = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = AppColors.ErrorRed)
                    Text("Support Starlight", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "If you find Starlight useful, you can support its continued development through a voluntary donation.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )

                    Surface(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        color = Color.White,
                        border = BorderStroke(2.dp, AppColors.ElectricBlue)
                    ) {
                        AsyncImage(
                            model = "file:///android_asset/images/starlight_qr.png",
                            contentDescription = "Donation QR Code",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                    }

                    Text(
                        "Scan the QR code using your banking or e-wallet app.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        color = AppColors.ElectricBlue
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDonateModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun OverviewMetricItem(title: String, amount: String, color: Color, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.IceBlue.copy(alpha = 0.7f)))
            Text(text = amount, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = color))
        }
    }
}
