package com.example.model;

/**
 * Priority level for SavingsGoal items.
 */
public enum GoalPriority {
    HIGH,
    MEDIUM,
    LOW;

    public static GoalPriority fromString(String value) {
        if (value == null) return MEDIUM;
        for (GoalPriority p : values()) {
            if (p.name().equalsIgnoreCase(value.trim())) return p;
        }
        return MEDIUM;
    }
}
