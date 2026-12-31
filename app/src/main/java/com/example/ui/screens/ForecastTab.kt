package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExpenseForecast
import com.example.model.SavingsGoal
import com.example.service.ForecastModel
import com.example.service.FundFlowFormatters.formatMoney
import com.example.service.FundFlowFormatters.formatShortDate
import com.example.ui.components.FundFlowCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ForecastUiState

@Composable
fun ForecastTab(
    currency: String,
    monthlyIncomeTarget: Double,
    stats: ForecastModel.HistoricalStats,
    goals: List<SavingsGoal>,
    forecasts: List<ExpenseForecast>,
    forecastState: ForecastUiState,
    onApplyStarterRule: (Double) -> Unit,
    onGenerateForecast: (String, Double, Double, Int, Double) -> Unit,
    onSaveGoalFromForecast: (String, Double, Double, Int, String?, () -> Unit) -> Unit,
    onNewBudget: () -> Unit,
    onNewGoal: () -> Unit,
    onOpenConsultation: () -> Unit
) {
    var goalName by remember(goals) { mutableStateOf(goals.firstOrNull()?.title ?: "Emergency Fund") }
    var goalTargetText by remember(goals) { mutableStateOf((goals.firstOrNull()?.targetDouble ?: 3000.0).toString()) }
    var allocatedText by remember(goals) { mutableStateOf((goals.firstOrNull()?.allocatedDouble ?: stats.totalSavingsAllocated).toString()) }
    var starterIncomeText by remember(monthlyIncomeTarget) {
        mutableStateOf(if (monthlyIncomeTarget > 0.0) monthlyIncomeTarget.toString() else "")
    }
    var periodMonths by remember { mutableIntStateOf(3) }
    var showSaveGoalDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_forecast_banner),
                    contentDescription = "AI spending forecast visual banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Text(
                            "Expense Forecast Guidance",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (stats.hasEnoughHistory) {
                                "Projected next month: ${formatMoney(stats.projectedNextMonthExpense, currency)}"
                            } else {
                                "50/30/20 Starter Rule ready while history builds"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB5F7E0),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Based on ${stats.recordCount} record(s) across ${stats.distinctMonthCount} month(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Inputs for Sequence 4 (Forecast + 50/30/20 fallback)
        item {
            FundFlowCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Configure Planning Target", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = goalName,
                        onValueChange = { goalName = it.take(80) },
                        label = { Text("Focus Goal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = goalTargetText,
                            onValueChange = { goalTargetText = it },
                            label = { Text("Goal Target ($currency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = allocatedText,
                            onValueChange = { allocatedText = it },
                            label = { Text("Allocated Now") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = starterIncomeText,
                        onValueChange = { starterIncomeText = it },
                        label = { Text("Monthly Income for 50/30/20 ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("starter_income_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 6, 12).forEach { m ->
                            FilterChip(
                                selected = periodMonths == m,
                                onClick = { periodMonths = m },
                                label = { Text("${m}M") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onGenerateForecast(
                                    goalName,
                                    goalTargetText.toDoubleOrNull() ?: 3000.0,
                                    allocatedText.toDoubleOrNull() ?: 0.0,
                                    periodMonths,
                                    starterIncomeText.toDoubleOrNull() ?: 2000.0
                                )
                            },
                            enabled = forecastState !is ForecastUiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("generate_ai_forecast_button")
                        ) {
                            if (forecastState is ForecastUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Analyzing...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (stats.hasEnoughHistory) "Generate Forecast" else "Run Guidance")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onApplyStarterRule(starterIncomeText.toDoubleOrNull() ?: 2000.0)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp).testTag("apply_starter_rule_button")
                        ) {
                            Text("50/30/20")
                        }
                    }
                }
            }
        }

        // Forecast Result / 50-30-20 Starter Rule
        when (forecastState) {
            is ForecastUiState.Error -> {
                item {
                    FundFlowCard {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = forecastState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            is ForecastUiState.NeedsIncome -> {
                item {
                    FundFlowCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Enter Monthly Income", style = MaterialTheme.typography.titleLarge)
                                StatusPill(label = "Starter Setup", tone = "WARNING")
                            }
                            Text(
                                forecastState.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = starterIncomeText,
                                onValueChange = { starterIncomeText = it },
                                label = { Text("Monthly Income ($currency)") },
                                placeholder = { Text("e.g., 2500") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("ask_monthly_income_input")
                            )
                            Button(
                                onClick = {
                                    onApplyStarterRule(starterIncomeText.trim().toDoubleOrNull() ?: 0.0)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("suggest_starter_budget_button")
                            ) {
                                Text("Suggest 50/30/20 Starter Budget")
                            }
                        }
                    }
                }
            }

            is ForecastUiState.StarterRule -> {
                val alloc = forecastState.allocation
                item {
                    FundFlowCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("50/30/20 Starter Rule", style = MaterialTheme.typography.titleLarge)
                                StatusPill(label = "Starter Guide", tone = "WARNING")
                            }
                            Text(
                                forecastState.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Monthly base: ${formatMoney(alloc.monthlyIncome.toDouble(), currency)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                StarterMetric("50% Needs", formatMoney(alloc.needs.toDouble(), currency), Modifier.weight(1f))
                                StarterMetric("30% Wants", formatMoney(alloc.wants.toDouble(), currency), Modifier.weight(1f))
                                StarterMetric("20% Savings", formatMoney(alloc.savings.toDouble(), currency), Modifier.weight(1f), highlight = true)
                            }
                            ChooseActionSection(
                                onNewBudget = onNewBudget,
                                onNewGoal = onNewGoal,
                                onOpenConsultation = onOpenConsultation
                            )
                        }
                    }
                }
            }

            is ForecastUiState.LocalForecast -> {
                val est = forecastState.forecastRecord.estAmount.toDouble()
                item {
                    FundFlowCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Predicted Next Month", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                StatusPill(
                                    label = if (forecastState.savedToCloud) "Saved" else "Saving...",
                                    tone = if (forecastState.savedToCloud) "SUCCESS" else "INFO"
                                )
                            }
                            Text(
                                formatMoney(est, currency),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                forecastState.methodLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                forecastState.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onGenerateForecast(
                                        goalName,
                                        goalTargetText.toDoubleOrNull() ?: 3000.0,
                                        allocatedText.toDoubleOrNull() ?: 0.0,
                                        periodMonths,
                                        starterIncomeText.toDoubleOrNull() ?: 0.0
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enhance_ai_forecast_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enhance with AI Guidance")
                            }
                            ChooseActionSection(
                                onNewBudget = onNewBudget,
                                onNewGoal = onNewGoal,
                                onOpenConsultation = onOpenConsultation
                            )
                        }
                    }
                }
            }

            is ForecastUiState.Success -> {
                val res = forecastState.result
                item {
                    FundFlowCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(res.headline, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                StatusPill(label = "AI Guidance", tone = "ACTIVE")
                            }
                            Text(res.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                        .padding(12.dp)
                                ) {
                                    Text("Est. Next Month", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "${formatMoney(res.estimatedLow, currency)} – ${formatMoney(res.estimatedHigh, currency)}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                        .padding(12.dp)
                                ) {
                                    Text("Recommended Save", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "${formatMoney(res.recommendedMonthlySavings, currency)}/mo",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            if (res.categoryAlerts.isNotEmpty()) {
                                Text("Watchlist Alerts", style = MaterialTheme.typography.titleSmall)
                                res.categoryAlerts.forEach { alert ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(alert, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (res.actionSteps.isNotEmpty()) {
                                Text("Recommended Action Steps", style = MaterialTheme.typography.titleSmall)
                                res.actionSteps.forEach { step ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(step, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            Text(
                                text = res.confidenceNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = { showSaveGoalDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_forecast_plan_button")
                            ) {
                                Text("Save Recommended Goal")
                            }
                            ChooseActionSection(
                                onNewBudget = onNewBudget,
                                onNewGoal = onNewGoal,
                                onOpenConsultation = onOpenConsultation
                            )
                        }
                    }
                }
            }

            else -> Unit
        }

        // Saved Expense Forecast History
        if (forecasts.isNotEmpty()) {
            item {
                Text("Saved Forecast History", style = MaterialTheme.typography.titleMedium)
            }
            items(forecasts, key = { it.forecastId }) { fc ->
                FundFlowCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Predicted: ${formatMoney(fc.predictedDouble, currency)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Window: ${formatShortDate(fc.periodStart)} – ${formatShortDate(fc.periodEnd)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = if (fc.aiSummary.isNotBlank() || fc.savingTips.isNotBlank()) "AI Saved" else "Saved",
                                tone = if (fc.aiSummary.isNotBlank()) "ACTIVE" else "INFO"
                            )
                        }
                        if (fc.aiSummary.isNotBlank()) {
                            Text(
                                fc.aiSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (fc.savingTips.isNotBlank()) {
                            Text(
                                fc.savingTips,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveGoalDialog && forecastState is ForecastUiState.Success) {
        val fc = forecastState.forecastRecord
        var title by remember { mutableStateOf(goalName.ifBlank { "Forecast Savings Goal" }) }
        var targetText by remember { mutableStateOf(goalTargetText) }
        var allocText by remember { mutableStateOf(allocatedText) }

        AlertDialog(
            onDismissRequest = { showSaveGoalDialog = false },
            title = { Text("Create Goal from Forecast") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Goal Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("Target Amount ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = allocText,
                        onValueChange = { allocText = it },
                        label = { Text("Allocated Now ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveGoalFromForecast(
                            title,
                            targetText.toDoubleOrNull() ?: 3000.0,
                            allocText.toDoubleOrNull() ?: 0.0,
                            periodMonths,
                            fc.forecastId.ifBlank { null }
                        ) { showSaveGoalDialog = false }
                    }
                ) { Text("Save Goal") }
            },
            dismissButton = { TextButton(onClick = { showSaveGoalDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StarterMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlight) IncomeGreen.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlight) IncomeGreen else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ChooseActionSection(
    onNewBudget: () -> Unit,
    onNewGoal: () -> Unit,
    onOpenConsultation: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Choose Next Action",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onNewBudget,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("choose_new_budget_button")
            ) {
                Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Budget", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = onNewGoal,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("choose_new_goal_button")
            ) {
                Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Goal", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        OutlinedButton(
            onClick = onOpenConsultation,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_consultation_from_plan_button")
        ) {
            Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Request Consultation")
        }
    }
}
