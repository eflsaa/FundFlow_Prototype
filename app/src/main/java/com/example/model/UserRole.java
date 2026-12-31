package com.example.model;

/**
 * Matches Class Diagram enum UserRole and ERD table USER_ROLES.
 */
public enum UserRole {
    PERSONAL_ACCOUNT_HOLDER,
    OPERATIONS_OFFICER,
    FINANCIAL_CONSULTANT;

    public static UserRole fromString(String value) {
        if (value == null) return PERSONAL_ACCOUNT_HOLDER;
        for (UserRole r : values()) {
            if (r.name().equalsIgnoreCase(value.trim())) return r;
        }
        return PERSONAL_ACCOUNT_HOLDER;
    }
}
