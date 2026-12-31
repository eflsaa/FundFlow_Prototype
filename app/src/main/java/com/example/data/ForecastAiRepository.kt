package com.example.data

import android.util.Log
import com.example.model.Budget
import com.example.service.ForecastModel
import com.example.service.FundFlowFormatters
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ForecastAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ForecastGuidanceResult(
    val estimatedLow: Double,
    val estimatedHigh: Double,
    val recommendedBudget: Double,
    val recommendedMonthlySavings: Double,
    val headline: String,
    val summary: String,
    val categoryAlerts: List<String>,
    val actionSteps: List<String>,
    val confidenceNote: String
)

class ForecastAiRepository {

    private val forecastSchema = Schema.obj(
        properties = mapOf(
            "estimatedLow" to Schema.double(description = "Conservative lower bound for next month's total expenses"),
            "estimatedHigh" to Schema.double(description = "Upper bound for next month's total expenses"),
            "recommendedBudget" to Schema.double(description = "Suggested total monthly spending cap"),
            "recommendedMonthlySavings" to Schema.double(description = "Suggested monthly savings target"),
            "headline" to Schema.string(description = "Short 5-8 word encouraging insight headline"),
            "summary" to Schema.string(description = "2-3 sentences explaining the forecast and savings guidance"),
            "categoryAlerts" to Schema.array(items = Schema.string(), description = "Up to 3 concise category alerts"),
            "actionSteps" to Schema.array(items = Schema.string(), description = "Up to 4 practical action steps"),
            "confidenceNote" to Schema.string(description = "Note stating estimates are guidance only")
        )
    )

    private fun forecastConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = forecastSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val systemPrompt = content {
        text(
            "You are FundFlow's personal budget planning guidance engine. " +
                "Analyze the user's real recorded personal finance history and output practical budget and savings guidance. " +
                "Never guarantee investment returns or offer regulated professional financial advice; frame estimates clearly as planning guidance."
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = forecastConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = forecastConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateForecastGuidance(
        stats: ForecastModel.HistoricalStats,
        currency: String,
        goalName: String,
        goalTarget: Double,
        allocatedSavings: Double,
        periodMonths: Int,
        budgets: List<Budget>
    ): ForecastGuidanceResult {
        val fmt = { v: Double -> FundFlowFormatters.formatMoney(v, currency) }
        val categoryBreakdown = if (stats.expenseByCategory.isEmpty()) {
            "No expenses logged yet this month."
        } else {
            stats.expenseByCategory.entries.joinToString("\n") { (cat, amt) -> "- $cat: ${fmt(amt)}" }
        }
        val budgetSummary = if (budgets.isEmpty()) {
            "No category budgets set."
        } else {
            budgets.joinToString("\n") { "- ${it.category}: ${fmt(it.limitDouble)} (${it.periodKey})" }
        }
        val trendSummary = if (stats.monthlyTrend.isEmpty()) {
            "No multi-month history yet."
        } else {
            stats.monthlyTrend.joinToString("\n") { "- ${it.periodKey}: Expense ${fmt(it.expense)}" }
        }

        val prompt = """
            Analyze this user's personal finance snapshot (currency: $currency) for a ${periodMonths}-month planning horizon:
            - Current savings balance: ${fmt(stats.currentSavings)}
            - Expense records logged: ${stats.recordCount} across ${stats.distinctMonthCount} month(s)
            - Current month expenses: ${fmt(stats.monthlyExpense)}
            - Statistical average monthly expense: ${fmt(stats.avgMonthlyExpense)}
            - ForecastModel predicted next-month expense: ${fmt(stats.projectedNextMonthExpense)}
            - Safe-to-spend remaining: ${fmt(stats.safeToSpend)}
            - Allocated savings across goals: ${fmt(stats.totalSavingsAllocated)}
            - Focus goal: ${goalName.ifBlank { "General emergency savings" }} (Target: ${fmt(goalTarget)}, Allocated: ${fmt(allocatedSavings)})

            Current month expense categories:
            $categoryBreakdown

            Configured budgets:
            $budgetSummary

            Recent monthly expense trend:
            $trendSummary

            Generate realistic next-month expense bounds, a recommended monthly budget cap, a realistic monthly savings target, concise category alerts, and concrete action steps.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) buffer.append(text)
            }
            buffer.toString()
        }

        require(jsonString.isNotBlank()) { "Model returned an empty forecast response." }
        val json = JSONObject(jsonString)
        val alertsArray = json.optJSONArray("categoryAlerts")
        val stepsArray = json.optJSONArray("actionSteps")

        return ForecastGuidanceResult(
            estimatedLow = json.optDouble("estimatedLow", stats.projectedNextMonthExpense * 0.9).coerceAtLeast(0.0),
            estimatedHigh = json.optDouble("estimatedHigh", stats.projectedNextMonthExpense * 1.1).coerceAtLeast(0.0),
            recommendedBudget = json.optDouble("recommendedBudget", stats.projectedNextMonthExpense).coerceAtLeast(0.0),
            recommendedMonthlySavings = json.optDouble("recommendedMonthlySavings", stats.currentSavings * 0.1).coerceAtLeast(0.0),
            headline = json.optString("headline", "Your Spending Forecast"),
            summary = json.optString("summary", "Keep tracking daily expenses for sharper estimates."),
            categoryAlerts = if (alertsArray != null) {
                (0 until alertsArray.length()).mapNotNull { alertsArray.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList(),
            actionSteps = if (stepsArray != null) {
                (0 until stepsArray.length()).mapNotNull { stepsArray.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList(),
            confidenceNote = json.optString(
                "confidenceNote",
                "Estimates are planning guidance based on your logged records, not guaranteed financial advice."
            )
        )
    }
}
