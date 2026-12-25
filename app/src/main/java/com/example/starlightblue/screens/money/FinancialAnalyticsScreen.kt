package com.example.starlightblue.screens.money

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.example.starlightblue.models.Account
import com.example.starlightblue.models.TransactionItem
import com.example.starlightblue.theme.AppColors
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialAnalyticsScreen(
    accounts: List<Account>,
    transactions: List<TransactionItem>,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    var filterPeriod by remember { mutableStateOf("Monthly") }
    val periods = listOf("Weekly", "Monthly", "Yearly", "All Time")

    val filteredTransactions = remember(transactions, filterPeriod) {
        val now = Calendar.getInstance()
        transactions.filter { tx ->
            if (!tx.transferTargetAccountId.isNullOrEmpty()) return@filter false
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            when (filterPeriod) {
                "Weekly" -> {
                    val weekAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
                    txCal.after(weekAgo)
                }
                "Monthly" -> {
                    txCal.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
                            txCal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                }
                "Yearly" -> {
                    txCal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                }
                else -> true
            }
        }
    }

    val totalIncome = remember(filteredTransactions) {
        filteredTransactions.filter { it.isIncome }.sumOf { it.amount }
    }
    val totalExpense = remember(filteredTransactions) {
        filteredTransactions.filter { !it.isIncome }.sumOf { it.amount }
    }
    val netSavings = totalIncome - totalExpense

    val categoryExpenses = remember(filteredTransactions) {
        filteredTransactions
            .filter { !it.isIncome }
            .groupBy { it.category ?: "Other" }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Financial Analytics") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Period Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    periods.forEach { period ->
                        FilterChip(
                            selected = filterPeriod == period,
                            onClick = { filterPeriod = period },
                            label = { Text(period) }
                        )
                    }
                }
            }

            // Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Financial Performance ($filterPeriod)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Income", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                Text(String.format(locale, "+₱%,.2f", totalIncome), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.SuccessGreen))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Expenses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                Text(String.format(locale, "-₱%,.2f", totalExpense), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.ErrorRed))
                            }
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Net Savings", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text(String.format(locale, "₱%,.2f", netSavings), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = if (netSavings >= 0) AppColors.ElectricBlue else AppColors.ErrorRed))
                        }
                    }
                }
            }

            // Expense Category Breakdown
            item {
                Text("Expense Categories", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            if (categoryExpenses.isEmpty()) {
                item {
                    Text("No expense transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            } else {
                items(categoryExpenses.size) { index ->
                    val (category, amount) = categoryExpenses[index]
                    val percentage = if (totalExpense > 0) (amount / totalExpense).toFloat() else 0f
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(category, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(String.format(locale, "₱%,.2f (%.1f%%)", amount, percentage * 100), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            LinearProgressIndicator(
                                progress = { percentage },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = AppColors.ElectricBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }

            // Account Balance Distribution
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Account Balance Distribution", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            val totalNetWorth = accounts.sumOf { it.balance }
            items(accounts.size) { index ->
                val acc = accounts[index]
                val share = if (totalNetWorth > 0) (acc.balance / totalNetWorth).toFloat() else 0f
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${acc.name} (${acc.type})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(String.format(locale, "₱%,.2f", acc.balance), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        LinearProgressIndicator(
                            progress = { share.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = AppColors.StarlightBlue,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
