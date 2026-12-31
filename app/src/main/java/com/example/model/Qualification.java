package com.example.model;

/**
 * Matches Class Diagram enum Qualification and ERD table APPLICATION_QUALIFICATION.
 */
public enum Qualification {
    CFP("CFP — Certified Financial Planner"),
    IFP("IFP — Islamic Financial Planner"),
    RFP("RFP — Registered Financial Planner"),
    SHARIAH_RFP("Shariah RFP"),
    CHFC("ChFC — Chartered Financial Consultant"),
    CFA("CFA — Chartered Financial Analyst"),
    OTHER("Other Relevant Qualification");

    private final String displayName;

    Qualification(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Qualification fromRaw(String raw) {
        if (raw == null || raw.trim().isEmpty()) return CFP;
        String norm = raw.trim().toUpperCase(java.util.Locale.ROOT);
        for (Qualification q : values()) {
            if (q.name().equals(norm)) return q;
        }
        if (norm.contains("SHARIAH")) return SHARIAH_RFP;
        if (norm.contains("IFP")) return IFP;
        if (norm.contains("RFP")) return RFP;
        if (norm.contains("CHFC")) return CHFC;
        if (norm.contains("CFA")) return CFA;
        if (norm.contains("CFP")) return CFP;
        return OTHER;
    }
}
