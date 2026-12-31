package com.example.model;

/**
 * Matches Class Diagram enum RequestStatus (used by StudentSubscriptionRequest, ConsultantApplication, FinancialConsultant).
 */
public enum RequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    REMOVED;

    public static RequestStatus fromString(String value) {
        if (value == null) return PENDING;
        for (RequestStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) return s;
        }
        return PENDING;
    }
}
