package com.example.starlightblue

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Note
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.starlightblue.screens.alarms.AlarmsScreen
import com.example.starlightblue.screens.calendar.CalendarScreen
import com.example.starlightblue.screens.dashboard.DashboardScreen
import com.example.starlightblue.screens.journal.JournalScreen
import com.example.starlightblue.screens.money.MoneyScreen
import com.example.starlightblue.screens.notes.NotesScreen
import com.example.starlightblue.screens.reminders.RemindersScreen
import com.example.starlightblue.screens.settings.SettingsScreen
import com.example.starlightblue.screens.splash.SplashScreen
import com.example.starlightblue.services.LocalStorageService
import com.example.starlightblue.theme.AppColors
import com.example.starlightblue.theme.StarlightBlueTheme
import com.example.starlightblue.widgets.WavyBottomBar

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Splash : Screen("splash", "Splash", Icons.Rounded.Star)
    object Home : Screen("home", "HOME", Icons.Rounded.Home)
    object Money : Screen("money", "MONEY", Icons.Rounded.AccountBalanceWallet)
    object Journal : Screen("journal", "JOURNAL", Icons.Rounded.Book)
    object Notes : Screen("notes", "NOTES", Icons.AutoMirrored.Rounded.Note)

    object Calendar : Screen("calendar", "Calendar", Icons.Rounded.CalendarMonth)
    object Reminders : Screen("reminders", "Reminders", Icons.Rounded.Notifications)
    object Alarms : Screen("alarms", "Alarms", Icons.Rounded.Alarm)
    object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)
    object About : Screen("about", "About", Icons.Rounded.Info)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarlightApp(initialRoute: String? = null) {
    val context = LocalContext.current
    val localStorage = remember { LocalStorageService(context) }
    var currentThemeMode by remember { mutableStateOf(localStorage.getThemeMode()) }

    val startRoute = remember { initialRoute ?: "splash" }
    var routeStack by remember { mutableStateOf(listOf(startRoute)) }
    val currentRoute = routeStack.lastOrNull() ?: "splash"

    fun navigateTo(route: String) {
        if (route == "home") {
            routeStack = listOf("home")
        } else if (routeStack.lastOrNull() != route) {
            routeStack = routeStack + route
        }
    }

    BackHandler(enabled = currentRoute != "home" && currentRoute != "splash") {
        if (routeStack.size > 1) {
            routeStack = routeStack.dropLast(1)
        }
    }

    StarlightBlueTheme(themeMode = currentThemeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    if (currentRoute != "splash") {
                        val tabs = listOf(Screen.Home, Screen.Money, Screen.Alarms, Screen.Notes)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                        (tab == Screen.Money && (currentRoute == "money_transactions" || currentRoute == "money_accounts" || currentRoute == "money")) ||
                                        (currentRoute == "calendar" || currentRoute == "calendar_add")
                                NavigationBarItem(
                                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                                    label = { Text(tab.title) },
                                    selected = selected,
                                    onClick = {
                                        if (currentRoute != tab.route) {
                                            navigateTo(tab.route)
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentRoute) {
                        "splash" -> SplashScreen(onNavigateToDashboard = { routeStack = listOf("home") })
                        Screen.Home.route -> DashboardScreen(onNavigate = { route -> navigateTo(route) })
                        Screen.Money.route -> MoneyScreen(initialSubScreen = "main")
                        "money_transactions" -> MoneyScreen(initialSubScreen = "transactions")
                        "money_accounts" -> MoneyScreen(initialSubScreen = "accounts")
                        "calendar" -> CalendarScreen(initialSubScreen = "main")
                        "calendar_add" -> CalendarScreen(initialSubScreen = "add")
                        Screen.Journal.route -> JournalScreen()
                        Screen.Notes.route -> NotesScreen()
                        "reminders" -> RemindersScreen()
                        "alarms" -> AlarmsScreen(initialTab = 0)
                        "timer" -> AlarmsScreen(initialTab = 1)
                        "settings" -> SettingsScreen(
                            currentTheme = currentThemeMode,
                            onThemeChanged = { newTheme ->
                                currentThemeMode = newTheme
                                localStorage.setThemeMode(newTheme)
                            },
                            onBack = {
                                if (routeStack.size > 1) routeStack = routeStack.dropLast(1) else navigateTo("home")
                            }
                        )
                        "about" -> AboutScreen(onBack = {
                            if (routeStack.size > 1) routeStack = routeStack.dropLast(1) else navigateTo("home")
                        })
                        else -> DashboardScreen(onNavigate = { route -> navigateTo(route) })
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = "file:///android_asset/images/starlight_logo.png",
                    contentDescription = "Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Starlight", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Version 1.0.0", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Starlight is your personal offline organizer designed to help you manage your finances, organize daily activities, save memories, and stay productive.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBack) {
                Text("Back to Dashboard")
            }
        }
    }
}
