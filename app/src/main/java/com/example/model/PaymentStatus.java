package com.example.model;

/**
 * Matches Class Diagram enum PaymentStatus.
 */
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED;

    public static PaymentStatus fromString(String value) {
        if (value == null) return PENDING;
        for (PaymentStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) return s;
        }
        return PENDING;
    }
}
