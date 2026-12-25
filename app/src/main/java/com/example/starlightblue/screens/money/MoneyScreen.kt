package com.example.starlightblue.screens.money

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.ConfigurationCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.starlightblue.database.DatabaseHelper
import com.example.starlightblue.models.Account
import com.example.starlightblue.models.TransactionItem
import com.example.starlightblue.theme.AppColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyScreen(initialSubScreen: String = "main") {
    val context = LocalContext.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val dbHelper = remember { DatabaseHelper.getInstance(context) }

    var accounts by remember { mutableStateOf(listOf<Account>()) }
    var transactions by remember { mutableStateOf(listOf<TransactionItem>()) }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Income", "Expense", "Transfer"
    var searchQuery by remember { mutableStateOf("") }

    // Navigation / Dialog states
    var currentSubScreen by remember { mutableStateOf(if (initialSubScreen == "transactions") "add_transaction" else if (initialSubScreen == "accounts") "add_account" else "main") }
    var accountToEdit by remember { mutableStateOf<Account?>(null) }
    var showBackupConfirmDialog by remember { mutableStateOf(false) }
    var showAddMenuDialog by remember { mutableStateOf(false) }
    var lastBackupDate by remember { mutableStateOf("Never") }

    BackHandler(enabled = currentSubScreen != "main") {
        currentSubScreen = "main"
    }

    fun loadData() {
        accounts = dbHelper.getAllAccounts()
        transactions = dbHelper.getAllTransactions()
    }

    LaunchedEffect(Unit) {
        dbHelper.seedSampleDataIfNeeded(context)
        loadData()
    }

    val totalNetWorth = accounts.sumOf { it.balance }
    val totalIncome = transactions.filter { it.isIncome && (it.transferTargetAccountId == null || it.transferTargetAccountId.isEmpty()) }.sumOf { it.amount }
    val totalExpense = transactions.filter { !it.isIncome && (it.transferTargetAccountId == null || it.transferTargetAccountId.isEmpty()) }.sumOf { it.amount }

    // Budget alert threshold (e.g., $1500)
    val budgetLimit = 1500.0
    val isBudgetExceeded = totalExpense > budgetLimit

    val filteredTransactions = transactions.filter { tx ->
        val matchesFilter = when (selectedFilter) {
            "Income" -> tx.isIncome && (tx.transferTargetAccountId == null || tx.transferTargetAccountId.isEmpty())
            "Expense" -> !tx.isIncome && (tx.transferTargetAccountId == null || tx.transferTargetAccountId.isEmpty())
            "Transfer" -> !tx.transferTargetAccountId.isNullOrEmpty()
            else -> true
        }
        val matchesSearch = searchQuery.isBlank() || tx.title.contains(searchQuery, ignoreCase = true) || (tx.category?.contains(searchQuery, ignoreCase = true) == true)
        matchesFilter && matchesSearch
    }

    when (currentSubScreen) {
        "add_account" -> {
            AccountFormScreen(
                onSave = { newAcc ->
                    dbHelper.insertAccount(newAcc)
                    loadData()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Account added successfully", Toast.LENGTH_SHORT).show()
                },
                onCancel = { currentSubScreen = "main" }
            )
            return
        }
        "edit_account" -> {
            AccountFormScreen(
                accountToEdit = accountToEdit,
                onSave = { updatedAcc ->
                    dbHelper.updateAccount(updatedAcc)
                    loadData()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Account updated successfully", Toast.LENGTH_SHORT).show()
                },
                onCancel = { currentSubScreen = "main" }
            )
            return
        }
        "add_transaction" -> {
            TransactionFormScreen(
                accounts = accounts,
                onSave = { newTx ->
                    dbHelper.insertTransaction(newTx)
                    loadData()
                    currentSubScreen = "main"
                    Toast.makeText(context, "Transaction recorded successfully", Toast.LENGTH_SHORT).show()
                },
                onCancel = { currentSubScreen = "main" }
            )
            return
        }
        "analytics" -> {
            FinancialAnalyticsScreen(
                accounts = accounts,
                transactions = transactions,
                onBack = { currentSubScreen = "main" }
            )
            return
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Money Organizer", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { currentSubScreen = "analytics" }) {
                        Icon(imageVector = Icons.Rounded.BarChart, contentDescription = "Analytics")
                    }
                    IconButton(onClick = { showBackupConfirmDialog = true }) {
                        Icon(imageVector = Icons.Rounded.CloudUpload, contentDescription = "Backup")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddMenuDialog = true },
                containerColor = AppColors.ElectricBlue,
                contentColor = Color.White,
                icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Card or Money", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            // Net Worth Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Total Net Worth",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        )
                        Text(
                            text = String.format(locale, "₱%,.2f", totalNetWorth),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Monthly Income", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                                Text(String.format(locale, "+₱%,.2f", totalIncome), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.SuccessGreen))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Monthly Expenses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                                Text(String.format(locale, "-₱%,.2f", totalExpense), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.ErrorRed))
                            }
                        }
                    }
                }
            }

            // Budget Exceeded Alert Banner
            if (isBudgetExceeded) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.ErrorRed.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.Warning, contentDescription = "Warning", tint = AppColors.ErrorRed)
                            Column {
                                Text("Budget Alert Exceeded!", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = AppColors.ErrorRed))
                                Text("Monthly expenses (₱${String.format(locale, "%,.2f", totalExpense)}) have exceeded your budget limit (₱${String.format(locale, "%,.2f", budgetLimit)}).", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Accounts Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Accounts & Wallets", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    TextButton(onClick = { currentSubScreen = "add_account" }) {
                        Text("+ Add Account")
                    }
                }
            }

            // Accounts List
            items(accounts) { acc ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            accountToEdit = acc
                            currentSubScreen = "edit_account"
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.ElectricBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (acc.type) {
                                        "GCash", "Maya" -> Icons.Rounded.PhoneAndroid
                                        "Savings" -> Icons.Rounded.Savings
                                        "Credit Card" -> Icons.Rounded.CreditCard
                                        else -> Icons.Rounded.AccountBalance
                                    },
                                    contentDescription = acc.type,
                                    tint = AppColors.ElectricBlue
                                )
                            }
                            Column {
                                Text(acc.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                                Text(acc.type, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = String.format(locale, "%s %.2f", acc.currency, acc.balance),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                onClick = {
                                    dbHelper.deleteAccount(acc.id)
                                    loadData()
                                    Toast.makeText(context, "Account deleted", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }

            // Transactions Section Header
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Transactions", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            // Transaction Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Income", "Expense", "Transfer").forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search transactions...") },
                    leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Transactions List
            if (filteredTransactions.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No transactions found.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    }
                }
            } else {
                items(filteredTransactions) { tx ->
                    val isTransferTx = !tx.transferTargetAccountId.isNullOrEmpty()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isTransferTx -> AppColors.ElectricBlue.copy(alpha = 0.15f)
                                                tx.isIncome -> AppColors.SuccessGreen.copy(alpha = 0.15f)
                                                else -> AppColors.ErrorRed.copy(alpha = 0.15f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isTransferTx -> Icons.Rounded.SwapHoriz
                                            tx.isIncome -> Icons.Rounded.ArrowDownward
                                            else -> Icons.Rounded.ArrowUpward
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            isTransferTx -> AppColors.ElectricBlue
                                            tx.isIncome -> AppColors.SuccessGreen
                                            else -> AppColors.ErrorRed
                                        }
                                    )
                                }
                                Column {
                                    Text(tx.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${tx.category ?: "General"} • ${SimpleDateFormat("MMM d, HH:mm", locale).format(Date(tx.timestamp))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${if (tx.isIncome) "+" else "-"}₱${String.format(locale, "%,.2f", tx.amount)}",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isTransferTx -> AppColors.ElectricBlue
                                            tx.isIncome -> AppColors.SuccessGreen
                                            else -> AppColors.ErrorRed
                                        }
                                    )
                                )
                                IconButton(
                                    onClick = {
                                        dbHelper.deleteTransaction(tx.id)
                                        loadData()
                                        Toast.makeText(context, "Transaction deleted", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Backup Confirmation Dialog
    if (showBackupConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBackupConfirmDialog = false },
            title = { Text("Export Local Backup") },
            text = { Text("Do you want to export an encrypted SQLite backup of your financial data to secure local storage? Last backup: $lastBackupDate") },
            confirmButton = {
                TextButton(onClick = {
                    showBackupConfirmDialog = false
                    val backupFile = File(context.getExternalFilesDir(null), "starlight_backup_${System.currentTimeMillis()}.db")
                    val success = dbHelper.backupDatabase(context, backupFile)
                    if (success) {
                        lastBackupDate = SimpleDateFormat("MMM d, yyyy HH:mm", locale).format(Date())
                        Toast.makeText(context, "Backup saved to ${backupFile.absolutePath}", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Backup failed", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddMenuDialog) {
        AlertDialog(
            onDismissRequest = { showAddMenuDialog = false },
            title = { Text("Add Card or Money", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Option 1: Add Card / Bank Account
                    Surface(
                        onClick = {
                            showAddMenuDialog = false
                            currentSubScreen = "add_account"
                        },
                        color = AppColors.DeepSapphire,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppColors.ElectricBlue.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = AppColors.StarGold)
                            }
                            Column {
                                Text("Add Card / Bank Account", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Create new e-wallet, savings, or credit account", style = MaterialTheme.typography.bodySmall, color = AppColors.IceBlue.copy(alpha = 0.8f))
                            }
                        }
                    }

                    // Option 2: Add Money / Transaction
                    Surface(
                        onClick = {
                            showAddMenuDialog = false
                            currentSubScreen = "add_transaction"
                        },
                        color = AppColors.DeepSapphire,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppColors.SuccessGreen.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = AppColors.SuccessGreen)
                            }
                            Column {
                                Text("Add Money / Transaction", fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Record income, expense, or money transfer", style = MaterialTheme.typography.bodySmall, color = AppColors.IceBlue.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMenuDialog = false }) { Text("Cancel") }
            }
        )
    }
}
