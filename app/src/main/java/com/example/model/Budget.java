package com.example.model;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Matches Class Diagram Budget extends FinancialPlan and ERD table BUDGETS.
 */
public class Budget extends FinancialPlan {
    private String category;
    private BigDecimal limitAmount;
    private String periodKey;

    public Budget() {
        super("", "", "", "BUDGET", "", new Date(), new Date());
        this.category = "OVERALL";
        this.limitAmount = BigDecimal.ZERO;
        this.periodKey = "";
    }

    public Budget(String planId, String holderId, String forecastId, String title,
                  Date startDate, Date endDate, String category, BigDecimal limitAmount, String periodKey) {
        super(planId, holderId, forecastId, "BUDGET", title, startDate, endDate);
        this.category = category != null ? category : "OVERALL";
        this.limitAmount = limitAmount != null ? limitAmount : BigDecimal.ZERO;
        this.periodKey = periodKey != null ? periodKey : "";
    }

    public void updLimit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget limit must be greater than zero.");
        }
        this.limitAmount = amount;
    }

    public BigDecimal getRemBudget(BigDecimal spent) {
        BigDecimal used = spent != null ? spent : BigDecimal.ZERO;
        return getLimitAmount().subtract(used);
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category != null ? category : "OVERALL"; }

    public BigDecimal getLimitAmount() { return limitAmount != null ? limitAmount : BigDecimal.ZERO; }
    public void setLimitAmount(BigDecimal limitAmount) { this.limitAmount = limitAmount != null ? limitAmount : BigDecimal.ZERO; }

    public double getLimitDouble() { return getLimitAmount().doubleValue(); }

    public String getPeriodKey() { return periodKey; }
    public void setPeriodKey(String periodKey) { this.periodKey = periodKey != null ? periodKey : ""; }
}
