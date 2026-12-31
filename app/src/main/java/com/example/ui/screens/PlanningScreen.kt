package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Budget
import com.example.model.ExpenseForecast
import com.example.model.GoalPriority
import com.example.model.SavingsGoal
import com.example.service.ForecastModel
import com.example.service.FundFlowFormatters.EXPENSE_CATEGORIES
import com.example.service.FundFlowFormatters.OVERALL_BUDGET_CATEGORY
import com.example.service.FundFlowFormatters.currentPeriodKey
import com.example.service.FundFlowFormatters.formatMoney
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryIcon
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ForecastUiState

@Composable
fun PlanningScreen(
    initialTab: Int,
    currency: String,
    monthlyIncomeTarget: Double,
    stats: ForecastModel.HistoricalStats,
    budgets: List<Budget>,
    goals: List<SavingsGoal>,
    forecasts: List<ExpenseForecast>,
    forecastState: ForecastUiState,
    onSaveBudget: (String?, String, Double, String, () -> Unit) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onSaveGoal: (String?, String, Double, Double, Long, GoalPriority, String, String?, () -> Unit) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onApplyStarterRule: (Double) -> Unit,
    onGenerateForecast: (String, Double, Double, Int, Double) -> Unit,
    onAutoEvaluateForecast: () -> Unit,
    onOpenConsultation: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(stats.recordCount, stats.allTimeExpense) {
        onAutoEvaluateForecast()
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabs = listOf("Budgets", "Goals", "Forecast")

    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "Plan & Forecast",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Budgets, savings goals, 50/30/20 starter rule & AI guidance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("planning_tab_${label.lowercase()}")
                    )
                }
            }

            when (selectedTab) {
                0 -> BudgetsTab(
                    currency = currency,
                    stats = stats,
                    budgets = budgets,
                    onAdd = {
                        editingBudget = null
                        showBudgetDialog = true
                    },
                    onEdit = {
                        editingBudget = it
                        showBudgetDialog = true
                    },
                    onDelete = onDeleteBudget
                )
                1 -> GoalsTab(
                    currency = currency,
                    goals = goals,
                    onAdd = {
                        editingGoal = null
                        showGoalDialog = true
                    },
                    onEdit = {
                        editingGoal = it
                        showGoalDialog = true
                    },
                    onDelete = onDeleteGoal
                )
                else -> ForecastTab(
                    currency = currency,
                    monthlyIncomeTarget = monthlyIncomeTarget,
                    stats = stats,
                    goals = goals,
                    forecasts = forecasts,
                    forecastState = forecastState,
                    onApplyStarterRule = onApplyStarterRule,
                    onGenerateForecast = onGenerateForecast,
                    onSaveGoalFromForecast = { title, target, allocated, months, forecastId, onDone ->
                        val targetDate = System.currentTimeMillis() + months * 30L * 24 * 60 * 60 * 1000
                        onSaveGoal(null, title, target, allocated, targetDate, GoalPriority.HIGH, "Linked to forecast guidance", forecastId, onDone)
                    },
                    onNewBudget = {
                        editingBudget = null
                        showBudgetDialog = true
                    },
                    onNewGoal = {
                        editingGoal = null
                        showGoalDialog = true
                    },
                    onOpenConsultation = onOpenConsultation
                )
            }
        }
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            existing = editingBudget,
            currency = currency,
            onDismiss = { showBudgetDialog = false },
            onSave = { cat, limit, period ->
                onSaveBudget(editingBudget?.planId, cat, limit, period) {
                    showBudgetDialog = false
                }
            }
        )
    }

    if (showGoalDialog) {
        GoalEditorDialog(
            existing = editingGoal,
            currency = currency,
            onDismiss = { showGoalDialog = false },
            onSave = { name, target, current, dateMillis, priority, note ->
                onSaveGoal(editingGoal?.planId, name, target, current, dateMillis, priority, note, editingGoal?.forecastId) {
                    showGoalDialog = false
                }
            }
        )
    }
}

@Composable
private fun BudgetsTab(
    currency: String,
    stats: ForecastModel.HistoricalStats,
    budgets: List<Budget>,
    onAdd: () -> Unit,
    onEdit: (Budget) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Monthly Spending Limits (${currentPeriodKey()})", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_budget_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Set Limit")
                }
            }
        }

        if (budgets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalance,
                    title = "No budgets yet",
                    subtitle = "Set an overall monthly spending cap or per-category limits to track planned vs actual expenses.",
                    actionLabel = "Create First Budget",
                    onAction = onAdd
                )
            }
        } else {
            items(budgets.sortedBy { if (it.category == OVERALL_BUDGET_CATEGORY) "" else it.category }, key = { it.planId }) { budget ->
                val actual = if (budget.category == OVERALL_BUDGET_CATEGORY) {
                    stats.monthlyExpense
                } else {
                    stats.expenseByCategory[budget.category] ?: 0.0
                }
                val limit = budget.limitDouble
                val ratio = if (limit > 0.0) (actual / limit).toFloat() else 0f
                val isOver = ratio >= 1f
                val isWarn = ratio >= 0.8f && !isOver
                val color = when {
                    isOver -> ExpenseCoral
                    isWarn -> WarningAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                FundFlowCard(modifier = Modifier.clickable { onEdit(budget) }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    categoryIcon(budget.category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (budget.category == OVERALL_BUDGET_CATEGORY) "Overall Monthly Budget" else budget.category,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(budget.periodKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                label = when {
                                    isOver -> "Over"
                                    isWarn -> "Warning"
                                    else -> "${(ratio * 100).toInt()}%"
                                },
                                tone = when {
                                    isOver -> "OVER"
                                    isWarn -> "WARNING"
                                    else -> "SUCCESS"
                                }
                            )
                            IconButton(onClick = { onDelete(budget.planId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { ratio.coerceIn(0f, 1f) },
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Actual: ${formatMoney(actual, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Limit: ${formatMoney(limit, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsTab(
    currency: String,
    goals: List<SavingsGoal>,
    onAdd: () -> Unit,
    onEdit: (SavingsGoal) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Savings Goals", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_goal_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Goal")
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Savings,
                    title = "No savings goals yet",
                    subtitle = "Create a goal like Emergency Fund, Tuition, or Travel and allocate savings step by step.",
                    actionLabel = "Create First Goal",
                    onAction = onAdd
                )
            }
        } else {
            items(goals, key = { it.planId }) { goal ->
                FundFlowCard(modifier = Modifier.clickable { onEdit(goal) }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Target by ${formatShortDate(goal.endDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = goal.priority.name,
                                tone = when (goal.priority) {
                                    GoalPriority.HIGH -> "OVER"
                                    GoalPriority.MEDIUM -> "WARNING"
                                    GoalPriority.LOW -> "INFO"
                                }
                            )
                            IconButton(onClick = { onDelete(goal.planId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { goal.progress },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(9.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${formatMoney(goal.allocatedDouble, currency)} saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${(goal.progress * 100).toInt()}% of ${formatMoney(goal.targetDouble, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Remaining: ${formatMoney(goal.remAmount.toDouble(), currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (goal.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(goal.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetEditorDialog(
    existing: Budget?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, String) -> Unit
) {
    val options = listOf(OVERALL_BUDGET_CATEGORY) + EXPENSE_CATEGORIES
    var category by remember(existing) { mutableStateOf(existing?.category ?: OVERALL_BUDGET_CATEGORY) }
    var limitText by remember(existing) { mutableStateOf(existing?.limitDouble?.toString() ?: "") }
    var periodKey by remember(existing) { mutableStateOf(existing?.periodKey?.ifBlank { currentPeriodKey() } ?: currentPeriodKey()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Set Budget Limit" else "Edit Budget Limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (cat == OVERALL_BUDGET_CATEGORY) "Overall" else cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = {
                        limitText = it
                        error = null
                    },
                    label = { Text("Monthly Limit ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("budget_limit_input")
                )
                OutlinedTextField(
                    value = periodKey,
                    onValueChange = { periodKey = it.take(16) },
                    label = { Text("Period (YYYY-MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = limitText.trim().toDoubleOrNull()
                    if (limit == null || limit <= 0.0) {
                        error = "Enter a valid limit greater than 0."
                    } else {
                        onSave(category, limit, periodKey)
                    }
                },
                modifier = Modifier.testTag("budget_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GoalEditorDialog(
    existing: SavingsGoal?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, Long, GoalPriority, String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var targetText by remember(existing) { mutableStateOf(existing?.targetDouble?.toString() ?: "") }
    var currentText by remember(existing) { mutableStateOf(existing?.allocatedDouble?.toString() ?: "0") }
    var monthsAheadText by remember(existing) { mutableStateOf("6") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: GoalPriority.MEDIUM) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Savings Goal" else "Edit Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); error = null },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_name_input")
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it; error = null },
                    label = { Text("Target Amount ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it; error = null },
                    label = { Text("Saved / Allocated Now ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("goal_current_input")
                )
                if (existing == null) {
                    OutlinedTextField(
                        value = monthsAheadText,
                        onValueChange = { monthsAheadText = it },
                        label = { Text("Target Horizon (months)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Note (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetText.trim().toDoubleOrNull()
                    val current = currentText.trim().toDoubleOrNull() ?: 0.0
                    val months = monthsAheadText.trim().toIntOrNull()?.coerceIn(1, 120) ?: 6
                    val targetDate = existing?.endDate?.time
                        ?: (System.currentTimeMillis() + months * 30L * 24 * 60 * 60 * 1000)
                    when {
                        name.isBlank() -> error = "Goal name is required."
                        target == null || target <= 0.0 -> error = "Enter a valid target amount."
                        current < 0.0 -> error = "Saved amount cannot be negative."
                        else -> onSave(name, target, current, targetDate, priority, note)
                    }
                },
                modifier = Modifier.testTag("goal_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
