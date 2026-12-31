package com.example.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;

/**
 * Matches Class Diagram SavingsGoal extends FinancialPlan and ERD table SAVINGS_GOALS.
 */
public class SavingsGoal extends FinancialPlan {
    private BigDecimal targetAmount;
    private BigDecimal allocatedSavings;
    private GoalPriority priority;
    private String note;

    public SavingsGoal() {
        super("", "", "", "SAVINGS_GOAL", "", new Date(), new Date());
        this.targetAmount = BigDecimal.ZERO;
        this.allocatedSavings = BigDecimal.ZERO;
        this.priority = GoalPriority.MEDIUM;
        this.note = "";
    }

    public SavingsGoal(String planId, String holderId, String forecastId, String title,
                       Date startDate, Date endDate, BigDecimal targetAmount,
                       BigDecimal allocatedSavings, GoalPriority priority, String note) {
        super(planId, holderId, forecastId, "SAVINGS_GOAL", title, startDate, endDate);
        this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO;
        this.allocatedSavings = allocatedSavings != null ? allocatedSavings : BigDecimal.ZERO;
        this.priority = priority != null ? priority : GoalPriority.MEDIUM;
        this.note = note != null ? note : "";
    }

    public void allocSaving(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Allocated savings cannot be negative.");
        }
        this.allocatedSavings = getAllocatedSavings().add(amount);
    }

    public void updTarget(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Target amount must be greater than zero.");
        }
        this.targetAmount = amount;
    }

    public BigDecimal getRemAmount() {
        BigDecimal rem = getTargetAmount().subtract(getAllocatedSavings());
        return rem.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : rem;
    }

    public float getProgress() {
        if (getTargetAmount().compareTo(BigDecimal.ZERO) <= 0) return 0f;
        BigDecimal ratio = getAllocatedSavings().divide(getTargetAmount(), 4, RoundingMode.HALF_UP);
        return Math.max(0f, Math.min(1f, ratio.floatValue()));
    }

    public BigDecimal getTargetAmount() { return targetAmount != null ? targetAmount : BigDecimal.ZERO; }
    public void setTargetAmount(BigDecimal targetAmount) { this.targetAmount = targetAmount != null ? targetAmount : BigDecimal.ZERO; }
    public double getTargetDouble() { return getTargetAmount().doubleValue(); }

    public BigDecimal getAllocatedSavings() { return allocatedSavings != null ? allocatedSavings : BigDecimal.ZERO; }
    public void setAllocatedSavings(BigDecimal allocatedSavings) { this.allocatedSavings = allocatedSavings != null ? allocatedSavings : BigDecimal.ZERO; }
    public double getAllocatedDouble() { return getAllocatedSavings().doubleValue(); }

    public GoalPriority getPriority() { return priority != null ? priority : GoalPriority.MEDIUM; }
    public void setPriority(GoalPriority priority) { this.priority = priority != null ? priority : GoalPriority.MEDIUM; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note != null ? note : ""; }
}
