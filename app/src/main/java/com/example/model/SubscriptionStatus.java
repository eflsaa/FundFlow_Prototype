package com.example.model;

/**
 * Matches Class Diagram enum SubscriptionStatus.
 */
public enum SubscriptionStatus {
    ACTIVE,
    CANCELLED,
    EXPIRED;

    public static SubscriptionStatus fromString(String value) {
        if (value == null) return EXPIRED;
        for (SubscriptionStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) return s;
        }
        return EXPIRED;
    }
}
