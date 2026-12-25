package com.example.starlightblue.screens.money

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.starlightblue.models.Account
import com.example.starlightblue.theme.AppColors
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountFormScreen(
    accountToEdit: Account? = null,
    onSave: (Account) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(accountToEdit?.name ?: "") }
    var type by remember { mutableStateOf(accountToEdit?.type ?: "Bank Account") }
    var initialBalanceStr by remember { mutableStateOf(accountToEdit?.initialBalance?.toString() ?: "0.0") }
    var currency by remember { mutableStateOf(accountToEdit?.currency ?: "USD") }
    var selectedColor by remember { mutableStateOf(accountToEdit?.color ?: "#087BFF") }
    var selectedIcon by remember { mutableStateOf(accountToEdit?.icon ?: "account_balance") }

    val accountTypes = listOf("Bank Account", "GCash", "Maya", "Cash Wallet", "Savings", "Credit Card")
    val currencies = listOf("USD", "PHP", "EUR", "GBP", "JPY")
    val colors = listOf("#087BFF", "#10B981", "#3B82F6", "#F59E0B", "#EF4444", "#8B5CF6")

    var expandedType by remember { mutableStateOf(false) }
    var expandedCurrency by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (accountToEdit == null) "Add New Account" else "Edit Account",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(onClick = onCancel) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider()

            // Account Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account Name (e.g. BPI Checking, GCash)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Account Type Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedType,
                onExpandedChange = { expandedType = !expandedType }
            ) {
                OutlinedTextField(
                    value = type,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Account Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedType) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedType,
                    onDismissRequest = { expandedType = false }
                ) {
                    accountTypes.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t) },
                            onClick = {
                                type = t
                                expandedType = false
                            }
                        )
                    }
                }
            }

            // Initial Balance
            OutlinedTextField(
                value = initialBalanceStr,
                onValueChange = { initialBalanceStr = it },
                label = { Text("Initial Balance") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Currency Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedCurrency,
                onExpandedChange = { expandedCurrency = !expandedCurrency }
            ) {
                OutlinedTextField(
                    value = currency,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Currency") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCurrency) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedCurrency,
                    onDismissRequest = { expandedCurrency = false }
                ) {
                    currencies.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c) },
                            onClick = {
                                currency = c
                                expandedCurrency = false
                            }
                        )
                    }
                }
            }

            // Color selection
            Text("Select Theme Color", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                colors.forEach { hex ->
                    val colorObj = Color(hex.toColorInt())
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colorObj)
                            .clickable { selectedColor = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedColor == hex) {
                            Icon(imageVector = Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val initBal = initialBalanceStr.toDoubleOrNull() ?: 0.0
                        val now = System.currentTimeMillis()
                        val account = Account(
                            id = accountToEdit?.id ?: "acc_${UUID.randomUUID().toString().substring(0, 8)}",
                            name = name.ifBlank { "My Account" },
                            type = type,
                            balance = accountToEdit?.balance ?: initBal,
                            initialBalance = initBal,
                            currency = currency,
                            color = selectedColor,
                            icon = selectedIcon,
                            createdAt = accountToEdit?.createdAt ?: now,
                            updatedAt = now
                        )
                        onSave(account)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ElectricBlue)
                ) {
                    Text("Save Account")
                }
            }
        }
    }
}
