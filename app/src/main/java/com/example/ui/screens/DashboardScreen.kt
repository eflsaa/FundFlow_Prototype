package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ExpenseForecast
import com.example.model.ExpenseRecord
import com.example.model.SavingsGoal
import com.example.model.Subscription
import com.example.model.User
import com.example.service.ForecastModel
import com.example.service.FundFlowFormatters.formatMoney
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.ui.components.EmeraldHeroBalanceCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryIcon
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.ExpenseCoralContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenContainer
import com.example.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    user: User?,
    subscription: Subscription,
    stats: ForecastModel.HistoricalStats,
    recentExpenses: List<ExpenseRecord>,
    goals: List<SavingsGoal>,
    forecasts: List<ExpenseForecast>,
    onQuickAction: (QuickRecordMode) -> Unit,
    onOpenRecords: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = user?.currency ?: "MYR"
    val displayName = user?.name?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "there"
    val planBadge = "${subscription.planType.name} PLAN"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Good to see you, $displayName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Your savings & monthly spending overview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clickable(onClick = onOpenAccount)
                            .testTag("dashboard_plan_badge")
                    ) {
                        Text(
                            text = planBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            item {
                EmeraldHeroBalanceCard(
                    label = "Current Savings Balance",
                    amount = stats.currentSavings,
                    currency = currency,
                    secondaryLeftLabel = "Spent This Month",
                    secondaryLeftValue = stats.monthlyExpense,
                    secondaryRightLabel = if (stats.overallBudgetLimit > 0.0) "Budget Left" else "Safe to Spend",
                    secondaryRightValue = stats.safeToSpend,
                    badgeText = if (stats.overallBudgetLimit > 0.0) "Budget Active" else "Live Balance"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Savings,
                        label = "Savings",
                        tint = IncomeGreen,
                        bg = IncomeGreenContainer,
                        onClick = { onQuickAction(QuickRecordMode.UPDATE_SAVINGS) },
                        modifier = Modifier.weight(1f).testTag("quick_update_savings")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Remove,
                        label = "Expense",
                        tint = ExpenseCoral,
                        bg = ExpenseCoralContainer,
                        onClick = { onQuickAction(QuickRecordMode.ADD_EXPENSE) },
                        modifier = Modifier.weight(1f).testTag("quick_add_expense")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.AutoGraph,
                        label = "Forecast",
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenForecast,
                        modifier = Modifier.weight(1f).testTag("quick_open_forecast")
                    )
                }
            }

            if (stats.overallBudgetLimit > 0.0) {
                item {
                    val ratio = (stats.monthlyExpense / stats.overallBudgetLimit).toFloat().coerceAtLeast(0f)
                    val isOver = ratio >= 1f
                    val isWarn = ratio >= 0.8f && !isOver
                    val barColor = when {
                        isOver -> ExpenseCoral
                        isWarn -> WarningAmber
                        else -> MaterialTheme.colorScheme.primary
                    }
                    FundFlowCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Monthly Budget Health", style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    label = when {
                                        isOver -> "Exceeded"
                                        isWarn -> "Near Limit"
                                        else -> "${(ratio * 100).toInt()}% used"
                                    },
                                    tone = when {
                                        isOver -> "OVER"
                                        isWarn -> "WARNING"
                                        else -> "SUCCESS"
                                    }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0f, 1f) },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(10.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Spent ${formatMoney(stats.monthlyExpense, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Limit ${formatMoney(stats.overallBudgetLimit, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isOver || isWarn) {
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = barColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isOver) "You have exceeded this month's spending cap."
                                        else "You've reached ${(ratio * 100).toInt()}% of your monthly limit.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            forecasts.firstOrNull()?.let { forecast ->
                item {
                    FundFlowCard(modifier = Modifier.clickable(onClick = onOpenForecast)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Latest Expense Forecast", style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(label = "Forecast", tone = "ACTIVE")
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MiniMetric(
                                    label = "Predicted Next Month",
                                    value = formatMoney(forecast.predictedDouble, currency),
                                    modifier = Modifier.weight(1f)
                                )
                                MiniMetric(
                                    label = "Period Start",
                                    value = formatShortDate(forecast.periodStart),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            goals.firstOrNull()?.let { goal ->
                item {
                    FundFlowCard(modifier = Modifier.clickable(onClick = onOpenForecast)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Savings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "${(goal.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { goal.progress },
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${formatMoney(goal.allocatedDouble, currency)} of ${formatMoney(goal.targetDouble, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Expenses",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onOpenRecords) {
                        Text("See all")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (recentExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "Start tracking your flow",
                        subtitle = "Update your current savings and record your first expense to unlock budget health and spending forecasts.",
                        actionLabel = "Add First Expense",
                        onAction = { onQuickAction(QuickRecordMode.ADD_EXPENSE) }
                    )
                }
            } else {
                items(recentExpenses.take(5), key = { it.expenseId }) { record ->
                    ExpenseRowCard(
                        record = record,
                        currency = currency,
                        onClick = onOpenRecords
                    )
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
fun ExpenseRowCard(
    record: ExpenseRecord,
    currency: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    FundFlowCard(
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ExpenseCoralContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(record.category),
                    contentDescription = record.category,
                    tint = ExpenseCoral,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(formatShortDate(record.expenseDateMillis))
                    append(" • ")
                    append(record.paymentMethod)
                    if (record.note.isNotBlank()) {
                        append(" • ")
                        append(record.note)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "-${formatMoney(record.amountDouble, currency)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ExpenseCoral,
                    fontWeight = FontWeight.Bold
                )
                trailing?.invoke()
            }
        }
    }
}
