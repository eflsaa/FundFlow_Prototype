package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ExpenseRecord
import com.example.model.SavingsBalance
import com.example.service.FundFlowFormatters.EXPENSE_CATEGORIES
import com.example.service.FundFlowFormatters.PAYMENT_METHODS
import com.example.service.FundFlowFormatters.formatMoney
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.service.FundFlowFormatters.startOfCurrentMonthMillis
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import java.math.BigDecimal
import java.util.Date
import java.util.Locale

enum class QuickRecordMode {
    UPDATE_SAVINGS,
    ADD_EXPENSE
}

private enum class BalanceDialogMode {
    ADD,
    SET
}

private enum class DateRangeFilter(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30("Last 30 Days"),
    ALL_TIME("All Time")
}

@Composable
fun TransactionsScreen(
    savingsBalance: SavingsBalance,
    expenseRecords: List<ExpenseRecord>,
    currency: String,
    initialQuickMode: QuickRecordMode?,
    onClearInitialQuickMode: () -> Unit,
    onAddBalance: (Double, () -> Unit) -> Unit = { _, done -> done() },
    onUpdateSavingsBalance: (Double, () -> Unit) -> Unit,
    onSaveExpense: (
        existingId: String?,
        amount: Double,
        category: String,
        paymentMethod: String,
        note: String,
        dateMillis: Long,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteExpense: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(DateRangeFilter.ALL_TIME) }
    var categoryFilter by remember { mutableStateOf("All") }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var showSavingsDialog by remember { mutableStateOf(false) }
    var balanceDialogMode by remember { mutableStateOf(BalanceDialogMode.SET) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var deleteCandidate by remember { mutableStateOf<ExpenseRecord?>(null) }

    LaunchedEffect(initialQuickMode) {
        when (initialQuickMode) {
            QuickRecordMode.UPDATE_SAVINGS -> {
                balanceDialogMode = BalanceDialogMode.SET
                showSavingsDialog = true
                onClearInitialQuickMode()
            }
            QuickRecordMode.ADD_EXPENSE -> {
                editingExpense = null
                showExpenseSheet = true
                onClearInitialQuickMode()
            }
            null -> Unit
        }
    }

    val filtered = remember(expenseRecords, searchQuery, dateFilter, categoryFilter) {
        val now = System.currentTimeMillis()
        val monthStart = startOfCurrentMonthMillis()
        val thirtyDaysAgo = now - 30L * 24 * 60 * 60 * 1000
        expenseRecords.filter { rec ->
            val matchesDate = when (dateFilter) {
                DateRangeFilter.THIS_MONTH -> rec.expenseDateMillis >= monthStart
                DateRangeFilter.LAST_30 -> rec.expenseDateMillis >= thirtyDaysAgo
                DateRangeFilter.ALL_TIME -> true
            }
            val matchesCategory = categoryFilter == "All" || rec.category == categoryFilter
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val matchesSearch = q.isEmpty() ||
                rec.category.lowercase(Locale.ROOT).contains(q) ||
                rec.note.lowercase(Locale.ROOT).contains(q) ||
                rec.paymentMethod.lowercase(Locale.ROOT).contains(q)
            matchesDate && matchesCategory && matchesSearch
        }
    }

    val filteredExpenseTotal = filtered.sumOf { it.amountDouble }

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Balance & Expenses",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Manage your current balance and log expenses (UC-003)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Editable Current Balance Card (UC-003: addBalance & updBalance)
                item {
                    FundFlowCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = "Current balance",
                                    tint = IncomeGreen,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Current Balance",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatMoney(savingsBalance.balance.toDouble(), currency),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = IncomeGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        balanceDialogMode = BalanceDialogMode.ADD
                                        showSavingsDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_balance_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Money")
                                }
                                OutlinedButton(
                                    onClick = {
                                        balanceDialogMode = BalanceDialogMode.SET
                                        showSavingsDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_savings_balance_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Set Balance")
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search category, note, or method") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transactions_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateRangeFilter.entries.forEach { range ->
                            FilterChip(
                                selected = dateFilter == range,
                                onClick = { dateFilter = range },
                                label = { Text(range.label) }
                            )
                        }
                        (listOf("All") + EXPENSE_CATEGORIES).forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                item {
                    FundFlowCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Filtered Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatMoney(filteredExpenseTotal, currency), style = MaterialTheme.typography.titleMedium, color = ExpenseCoral)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Records", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${filtered.size}", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = "No expense records found",
                            subtitle = "Add a new expense record manually or adjust your search and filter selections.",
                            actionLabel = "Record Expense",
                            onAction = {
                                editingExpense = null
                                showExpenseSheet = true
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.expenseId }) { rec ->
                        ExpenseRowCard(
                            record = rec,
                            currency = currency,
                            onClick = {
                                editingExpense = rec
                                showExpenseSheet = true
                            },
                            trailing = {
                                IconButton(
                                    onClick = { deleteCandidate = rec },
                                    modifier = Modifier.testTag("delete_expense_${rec.expenseId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete expense",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingExpense = null
                showExpenseSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_expense_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Record expense")
        }
    }

    if (showSavingsDialog) {
        SavingsBalanceDialog(
            initialMode = balanceDialogMode,
            currentBalance = savingsBalance.balance.toDouble(),
            currency = currency,
            onDismiss = { showSavingsDialog = false },
            onAdd = { amount ->
                onAddBalance(amount) {
                    showSavingsDialog = false
                }
            },
            onSet = { newBalance ->
                onUpdateSavingsBalance(newBalance) {
                    showSavingsDialog = false
                }
            }
        )
    }

    if (showExpenseSheet) {
        ExpenseEditorSheet(
            existing = editingExpense,
            currency = currency,
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
            },
            onSave = { amount, category, paymentMethod, note, dateMillis ->
                onSaveExpense(
                    editingExpense?.expenseId, amount, category, paymentMethod, note, dateMillis
                ) {
                    showExpenseSheet = false
                    editingExpense = null
                }
            }
        )
    }

    deleteCandidate?.let { rec ->
        ConfirmActionDialog(
            title = "Delete Expense",
            message = "Remove ${rec.category} (${formatMoney(rec.amountDouble, currency)}) permanently?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteExpense(rec.expenseId)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun SavingsBalanceDialog(
    initialMode: BalanceDialogMode,
    currentBalance: Double,
    currency: String,
    onDismiss: () -> Unit,
    onAdd: (Double) -> Unit,
    onSet: (Double) -> Unit
) {
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var balanceText by remember(mode) {
        mutableStateOf(
            if (mode == BalanceDialogMode.SET && currentBalance > 0.0) currentBalance.toString() else ""
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (mode == BalanceDialogMode.ADD) "Add Money to Balance" else "Set Current Balance")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == BalanceDialogMode.ADD,
                        onClick = {
                            mode = BalanceDialogMode.ADD
                            error = null
                        },
                        label = { Text("Add Money") },
                        modifier = Modifier.testTag("balance_mode_add_chip")
                    )
                    FilterChip(
                        selected = mode == BalanceDialogMode.SET,
                        onClick = {
                            mode = BalanceDialogMode.SET
                            error = null
                        },
                        label = { Text("Set Balance") },
                        modifier = Modifier.testTag("balance_mode_set_chip")
                    )
                }
                Text(
                    text = if (mode == BalanceDialogMode.ADD) {
                        "Enter the amount received to add to your current balance (${formatMoney(currentBalance, currency)})."
                    } else {
                        "Enter the exact total balance currently available across your accounts or wallet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        error = null
                    },
                    label = {
                        Text(
                            if (mode == BalanceDialogMode.ADD) "Amount to Add ($currency)"
                            else "Current Balance ($currency)"
                        )
                    },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_balance_input")
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = balanceText.trim().toDoubleOrNull()
                    if (mode == BalanceDialogMode.ADD) {
                        if (value == null || value <= 0.0) {
                            error = "Enter a valid amount greater than 0."
                        } else {
                            onAdd(value)
                        }
                    } else {
                        if (value == null || value < 0.0) {
                            error = "Enter a valid non-negative balance amount."
                        } else {
                            onSet(value)
                        }
                    }
                },
                modifier = Modifier.testTag("savings_balance_save_button")
            ) {
                Text(if (mode == BalanceDialogMode.ADD) "Add" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditorSheet(
    existing: ExpenseRecord?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember(existing) {
        mutableStateOf(existing?.amountDouble?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var category by remember(existing) {
        mutableStateOf(existing?.category?.takeIf { it in EXPENSE_CATEGORIES } ?: EXPENSE_CATEGORIES.first())
    }
    var paymentMethod by remember(existing) {
        mutableStateOf(existing?.paymentMethod?.takeIf { it in PAYMENT_METHODS } ?: PAYMENT_METHODS.first())
    }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var dateMillis by remember(existing) {
        mutableLongStateOf(existing?.expenseDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing == null) "Record Expense" else "Edit Expense",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Amount ($currency)") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EXPENSE_CATEGORIES.forEach { choice ->
                    FilterChip(
                        selected = category == choice,
                        onClick = { category = choice },
                        label = { Text(choice) }
                    )
                }
            }

            Text("Payment Method", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PAYMENT_METHODS.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) }
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Date: ${formatShortDate(dateMillis)}")
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 240) note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Campus lunch or bus fare") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val amount = amountText.trim().toDoubleOrNull() ?: 0.0
                    val candidate = ExpenseRecord(
                        existing?.expenseId.orEmpty(),
                        "",
                        BigDecimal.valueOf(amount),
                        category,
                        paymentMethod,
                        note,
                        Date(dateMillis)
                    )
                    if (!candidate.isValid) {
                        validationError = "Enter a valid amount (> 0), category, and date."
                    } else {
                        onSave(amount, category, paymentMethod, note, dateMillis)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("expense_save_button")
            ) {
                Text(if (existing == null) "Save Expense" else "Update Expense")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
