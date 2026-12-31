package com.example.model;

/**
 * Matches Class Diagram enum RegulatoryCategory and ERD field CONSULTANT_APPLICATION.regulatoryCategory.
 */
public enum RegulatoryCategory {
    SC_CMSRL("SC CMSRL (Securities Commission)"),
    BNM_FA("BNM Financial Adviser (FA)"),
    FIMM_UTC("FIMM Unit Trust Consultant"),
    BNM_TAKAFUL_FA("BNM Takaful Financial Adviser"),
    OTHER("Other Malaysian Regulatory License");

    private final String displayName;

    RegulatoryCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static RegulatoryCategory fromRaw(String raw) {
        if (raw == null || raw.trim().isEmpty()) return SC_CMSRL;
        String norm = raw.trim().toUpperCase(java.util.Locale.ROOT);
        for (RegulatoryCategory c : values()) {
            if (c.name().equals(norm) || c.displayName.toUpperCase(java.util.Locale.ROOT).contains(norm)) {
                return c;
            }
        }
        if (norm.contains("BNM") && norm.contains("TAKAFUL")) return BNM_TAKAFUL_FA;
        if (norm.contains("BNM")) return BNM_FA;
        if (norm.contains("FIMM")) return FIMM_UTC;
        if (norm.contains("SC") || norm.contains("CMSRL")) return SC_CMSRL;
        return OTHER;
    }
}
