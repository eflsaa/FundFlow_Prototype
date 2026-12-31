package com.example.model;

/**
 * Matches Class Diagram enum SubscriptionTier.
 */
public enum SubscriptionTier {
    FREE,
    PRO,
    STUDENT;

    public static SubscriptionTier fromString(String value) {
        if (value == null) return FREE;
        for (SubscriptionTier t : values()) {
            if (t.name().equalsIgnoreCase(value.trim())) return t;
        }
        return FREE;
    }
}
