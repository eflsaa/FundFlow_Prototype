package com.example.model;

/**
 * Matches Class Diagram enum ConsultationStatus.
 */
public enum ConsultationStatus {
    OPEN,
    ACTIVE,
    DECLINED,
    CLOSED;

    public static ConsultationStatus fromString(String value) {
        if (value == null) return OPEN;
        for (ConsultationStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) return s;
        }
        return OPEN;
    }
}
