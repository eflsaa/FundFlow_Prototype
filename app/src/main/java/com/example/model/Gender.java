package com.example.model;

/**
 * Matches Class Diagram enum Gender and ERD field USER.gender.
 */
public enum Gender {
    MALE("Male"),
    FEMALE("Female"),
    PREFER_NOT_TO_SAY("Prefer not to say");

    private final String displayName;

    Gender(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Gender fromRaw(String raw) {
        if (raw == null || raw.trim().isEmpty()) return PREFER_NOT_TO_SAY;
        String norm = raw.trim().toUpperCase(java.util.Locale.ROOT);
        for (Gender g : values()) {
            if (g.name().equals(norm) || g.displayName.equalsIgnoreCase(raw.trim())) {
                return g;
            }
        }
        return PREFER_NOT_TO_SAY;
    }
}
