package com.example.model;

/**
 * Matches Class Diagram enum SharedDataType and ERD table CONSULTATION_SHARED_DATA.
 */
public enum SharedDataType {
    CURRENT_BALANCE("Current Balance"),
    EXPENSE_RECORDS("Expense Records"),
    FINANCIAL_PLANS("Financial Plans"),
    BUDGETS("Budgets"),
    SAVINGS_GOALS("Savings Goals"),
    EXPENSE_FORECASTS("Expense Forecasts");

    private final String label;

    SharedDataType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
