package com.example.service;

import com.example.model.Budget;
import com.example.model.ExpenseForecast;
import com.example.model.ExpenseRecord;
import com.example.model.SavingsBalance;
import com.example.model.SavingsGoal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Matches Class Diagram <<Service>> ForecastModel and Sequence 4 50/30/20 starter rule.
 */
public class ForecastModel {

    public static final int MIN_MONTHS_FOR_HISTORY_FORECAST = 2;
    public static final int MIN_RECORDS_FOR_HISTORY_FORECAST = 3;

    public static class StarterAllocation {
        public final BigDecimal monthlyIncome;
        public final BigDecimal needs;   // 50%
        public final BigDecimal wants;   // 30%
        public final BigDecimal savings; // 20%

        public StarterAllocation(BigDecimal monthlyIncome, BigDecimal needs,
                                 BigDecimal wants, BigDecimal savings) {
            this.monthlyIncome = monthlyIncome;
            this.needs = needs;
            this.wants = wants;
            this.savings = savings;
        }
    }

    public static class MonthlyPoint {
        public final String periodKey;
        public final String label;
        public final double expense;

        public MonthlyPoint(String periodKey, String label, double expense) {
            this.periodKey = periodKey;
            this.label = label;
            this.expense = expense;
        }
    }

    public static class HistoricalStats {
        public final double currentSavings;
        public final double monthlyExpense;
        public final double allTimeExpense;
        public final double totalSavingsAllocated;
        public final double avgMonthlyExpense;
        public final double projectedNextMonthExpense;
        public final double safeToSpend;
        public final double overallBudgetLimit;
        public final Map<String, Double> expenseByCategory;
        public final int recordCount;
        public final int distinctMonthCount;
        public final boolean hasEnoughHistory;
        public final List<MonthlyPoint> monthlyTrend;

        public HistoricalStats(double currentSavings, double monthlyExpense, double allTimeExpense,
                               double totalSavingsAllocated, double avgMonthlyExpense,
                               double projectedNextMonthExpense, double safeToSpend,
                               double overallBudgetLimit, Map<String, Double> expenseByCategory,
                               int recordCount, int distinctMonthCount, boolean hasEnoughHistory,
                               List<MonthlyPoint> monthlyTrend) {
            this.currentSavings = currentSavings;
            this.monthlyExpense = monthlyExpense;
            this.allTimeExpense = allTimeExpense;
            this.totalSavingsAllocated = totalSavingsAllocated;
            this.avgMonthlyExpense = avgMonthlyExpense;
            this.projectedNextMonthExpense = projectedNextMonthExpense;
            this.safeToSpend = safeToSpend;
            this.overallBudgetLimit = overallBudgetLimit;
            this.expenseByCategory = expenseByCategory;
            this.recordCount = recordCount;
            this.distinctMonthCount = distinctMonthCount;
            this.hasEnoughHistory = hasEnoughHistory;
            this.monthlyTrend = monthlyTrend;
        }
    }

    /**
     * Checks whether enough expense history exists to run statistical prediction.
     */
    public boolean hasEnoughHistory(List<ExpenseRecord> records) {
        if (records == null || records.size() < MIN_RECORDS_FOR_HISTORY_FORECAST) {
            return false;
        }
        Map<String, Double> byMonth = groupExpensesByMonth(records);
        return byMonth.size() >= MIN_MONTHS_FOR_HISTORY_FORECAST;
    }

    /**
     * Class Diagram method: +predict(List<ExpenseRecord> records): ExpenseForecast
     *
     * Uses on-device Ordinary Least-Squares (OLS) linear regression across monthly totals
     * when 3+ distinct months exist, and falls back to weighted historical average (65%) +
     * current-month run-rate (35%) when 2 months exist.
     */
    public ExpenseForecast predict(String holderId, List<ExpenseRecord> records) {
        double estimated = 0.0;
        if (records != null && !records.isEmpty()) {
            Map<String, Double> byMonth = groupExpensesByMonth(records);
            List<Double> monthlyTotals = new ArrayList<>(byMonth.values());
            double avgMonthly = 0.0;
            for (double v : monthlyTotals) avgMonthly += v;
            if (!monthlyTotals.isEmpty()) avgMonthly /= monthlyTotals.size();

            String currentKey = FundFlowFormatters.currentPeriodKey();
            double currentMonthSpend = byMonth.containsKey(currentKey) ? byMonth.get(currentKey) : 0.0;

            Calendar cal = Calendar.getInstance();
            int dayOfMonth = Math.max(1, cal.get(Calendar.DAY_OF_MONTH));
            int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            double runRate = currentMonthSpend > 0.0 ? (currentMonthSpend / dayOfMonth) * daysInMonth : 0.0;

            if (monthlyTotals.size() >= 3) {
                // OLS linear regression on monthly index x = 0..n-1, projecting x = n
                int n = monthlyTotals.size();
                // Replace the in-progress current month with its run-rate if higher signal, while keeping trend stable
                double[] y = new double[n];
                int idx = 0;
                for (Map.Entry<String, Double> entry : byMonth.entrySet()) {
                    if (entry.getKey().equals(currentKey) && dayOfMonth < daysInMonth && entry.getValue() > 0.0) {
                        // Blend partial current month toward its run-rate only after day 5 to avoid early-month spikes
                        y[idx] = dayOfMonth >= 5 ? (entry.getValue() * 0.4 + runRate * 0.6) : avgMonthly;
                    } else {
                        y[idx] = entry.getValue();
                    }
                    idx++;
                }
                double sumX = 0.0, sumY = 0.0, sumXY = 0.0, sumXX = 0.0;
                for (int i = 0; i < n; i++) {
                    sumX += i;
                    sumY += y[i];
                    sumXY += i * y[i];
                    sumXX += i * i;
                }
                double denom = (n * sumXX) - (sumX * sumX);
                double regEstimate = avgMonthly;
                if (Math.abs(denom) > 1e-9) {
                    double slope = ((n * sumXY) - (sumX * sumY)) / denom;
                    double intercept = (sumY - slope * sumX) / n;
                    regEstimate = intercept + slope * n;
                }
                // Guard against runaway negative/extreme extrapolation: clamp to [0.5x..1.8x] of mean and blend slightly
                double clamped = Math.max(avgMonthly * 0.5, Math.min(avgMonthly * 1.8, regEstimate));
                estimated = (clamped * 0.75) + (avgMonthly * 0.25);
            } else if (monthlyTotals.size() >= 2) {
                double effectiveRunRate = runRate > 0.0 ? runRate : avgMonthly;
                estimated = (avgMonthly * 0.65) + (effectiveRunRate * 0.35);
            } else {
                estimated = runRate > 0.0 ? runRate : avgMonthly;
            }
        }

        Calendar nextStart = Calendar.getInstance();
        nextStart.add(Calendar.MONTH, 1);
        nextStart.set(Calendar.DAY_OF_MONTH, 1);
        nextStart.set(Calendar.HOUR_OF_DAY, 0);
        nextStart.set(Calendar.MINUTE, 0);
        nextStart.set(Calendar.SECOND, 0);
        nextStart.set(Calendar.MILLISECOND, 0);

        Calendar nextEnd = (Calendar) nextStart.clone();
        nextEnd.set(Calendar.DAY_OF_MONTH, nextEnd.getActualMaximum(Calendar.DAY_OF_MONTH));

        BigDecimal predicted = BigDecimal.valueOf(Math.max(0.0, estimated)).setScale(2, RoundingMode.HALF_UP);
        return new ExpenseForecast(
                UUID.randomUUID().toString(),
                holderId,
                predicted,
                nextStart.getTime(),
                nextEnd.getTime()
        );
    }

    /**
     * Describes which on-device forecasting algorithm applies to the given expense records.
     */
    public String describeMethod(List<ExpenseRecord> records) {
        if (!hasEnoughHistory(records)) {
            return "50/30/20 Starter Rule";
        }
        int months = groupExpensesByMonth(records).size();
        if (months >= 3) {
            return "On-Device Linear Regression (" + months + " months)";
        }
        return "Weighted Average + Run-Rate (" + months + " months)";
    }

    /**
     * Sequence 4 starter rule when insufficient history exists: 50% Needs / 30% Wants / 20% Savings.
     */
    public StarterAllocation applyStarterRule503020(BigDecimal monthlyIncome) {
        BigDecimal income = (monthlyIncome != null && monthlyIncome.compareTo(BigDecimal.ZERO) > 0)
                ? monthlyIncome : BigDecimal.ZERO;
        BigDecimal needs = income.multiply(BigDecimal.valueOf(0.50)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal wants = income.multiply(BigDecimal.valueOf(0.30)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savings = income.multiply(BigDecimal.valueOf(0.20)).setScale(2, RoundingMode.HALF_UP);
        return new StarterAllocation(income, needs, wants, savings);
    }

    public HistoricalStats computeStats(
            SavingsBalance savingsBalance,
            List<ExpenseRecord> records,
            List<Budget> budgets,
            List<SavingsGoal> goals
    ) {
        double savings = savingsBalance != null ? savingsBalance.getBalance().doubleValue() : 0.0;
        List<ExpenseRecord> safeRecords = records != null ? records : Collections.emptyList();
        List<Budget> safeBudgets = budgets != null ? budgets : Collections.emptyList();
        List<SavingsGoal> safeGoals = goals != null ? goals : Collections.emptyList();

        String currentKey = FundFlowFormatters.currentPeriodKey();
        double monthlyExpense = 0.0;
        double allTimeExpense = 0.0;
        Map<String, Double> catTotals = new LinkedHashMap<>();

        for (ExpenseRecord r : safeRecords) {
            if (r == null || !r.isValid()) continue;
            double amt = r.getAmountDouble();
            allTimeExpense += amt;
            if (FundFlowFormatters.periodKeyOf(r.getExpenseDateMillis()).equals(currentKey)) {
                monthlyExpense += amt;
                double prev = catTotals.containsKey(r.getCategory()) ? catTotals.get(r.getCategory()) : 0.0;
                catTotals.put(r.getCategory(), prev + amt);
            }
        }

        // Sort categories descending
        List<Map.Entry<String, Double>> sortedCats = new ArrayList<>(catTotals.entrySet());
        sortedCats.sort(Comparator.comparingDouble(Map.Entry<String, Double>::getValue).reversed());
        Map<String, Double> expenseByCategory = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : sortedCats) {
            expenseByCategory.put(e.getKey(), e.getValue());
        }

        double totalAllocated = 0.0;
        for (SavingsGoal g : safeGoals) {
            if (g != null) totalAllocated += g.getAllocatedDouble();
        }

        double overallBudget = 0.0;
        for (Budget b : safeBudgets) {
            if (b != null && FundFlowFormatters.OVERALL_BUDGET_CATEGORY.equals(b.getCategory())
                    && currentKey.equals(b.getPeriodKey())) {
                overallBudget = b.getLimitDouble();
                break;
            }
        }
        if (overallBudget == 0.0) {
            for (Budget b : safeBudgets) {
                if (b != null && FundFlowFormatters.OVERALL_BUDGET_CATEGORY.equals(b.getCategory())) {
                    overallBudget = b.getLimitDouble();
                    break;
                }
            }
        }

        Map<String, Double> byMonth = groupExpensesByMonth(safeRecords);
        List<String> keys = new ArrayList<>(byMonth.keySet());
        int startIdx = Math.max(0, keys.size() - 6);
        List<MonthlyPoint> trend = new ArrayList<>();
        double monthSum = 0.0;
        for (double v : byMonth.values()) monthSum += v;
        double avgMonthly = byMonth.isEmpty() ? 0.0 : monthSum / byMonth.size();

        for (int i = startIdx; i < keys.size(); i++) {
            String k = keys.get(i);
            trend.add(new MonthlyPoint(k, FundFlowFormatters.formatMonthLabel(k), byMonth.get(k)));
        }

        ExpenseForecast forecast = predict("", safeRecords);
        double safeToSpend = overallBudget > 0.0
                ? (overallBudget - monthlyExpense)
                : (savings - monthlyExpense);

        return new HistoricalStats(
                savings,
                monthlyExpense,
                allTimeExpense,
                totalAllocated,
                avgMonthly,
                forecast.getPredictedDouble(),
                safeToSpend,
                overallBudget,
                expenseByCategory,
                safeRecords.size(),
                byMonth.size(),
                hasEnoughHistory(safeRecords),
                trend
        );
    }

    private Map<String, Double> groupExpensesByMonth(List<ExpenseRecord> records) {
        Map<String, Double> byMonth = new TreeMap<>();
        for (ExpenseRecord r : records) {
            if (r == null || !r.isValid()) continue;
            String key = FundFlowFormatters.periodKeyOf(r.getExpenseDateMillis());
            double prev = byMonth.containsKey(key) ? byMonth.get(key) : 0.0;
            byMonth.put(key, prev + r.getAmountDouble());
        }
        return byMonth;
    }

    public static Date firstDayOfCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
