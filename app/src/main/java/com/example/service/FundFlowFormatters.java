package com.example.service;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure Java formatting helpers and constants used across FundFlow.
 */
public final class FundFlowFormatters {

    public static final String OVERALL_BUDGET_CATEGORY = "OVERALL";
    public static final String OFFICER_OFFICIAL_EMAIL = "ops@fundflow.my";
    public static final String OFFICER_BOOTSTRAP_EMAIL = "s75412@ocean.umt.edu.my";

    public static boolean isOfficerEmail(String email) {
        if (email == null) return false;
        return email.equalsIgnoreCase(OFFICER_OFFICIAL_EMAIL)
                || email.equalsIgnoreCase(OFFICER_BOOTSTRAP_EMAIL);
    }

    public static final List<String> MALAYSIAN_LICENSE_TYPES = Arrays.asList(
            "SC CMSRL",
            "BNM FA",
            "FIMM",
            "Other Malaysian License"
    );

    public static final List<String> MALAYSIAN_QUALIFICATIONS = Arrays.asList(
            "CFP",
            "IFP",
            "RFP",
            "ChFC",
            "Other"
    );

    public static final List<String> GENDER_OPTIONS = Arrays.asList(
            "Male",
            "Female",
            "Prefer not to say"
    );

    public static final List<String> MALAYSIAN_INSTITUTIONS = Arrays.asList(
            "Universiti Malaysia Terengganu (UMT)",
            "Universiti Malaya (UM)",
            "Universiti Sains Malaysia (USM)",
            "Universiti Kebangsaan Malaysia (UKM)",
            "Universiti Putra Malaysia (UPM)",
            "Universiti Teknologi Malaysia (UTM)",
            "Universiti Teknologi MARA (UiTM)",
            "International Islamic University Malaysia (IIUM)",
            "Universiti Utara Malaysia (UUM)",
            "Universiti Malaysia Sarawak (UNIMAS)",
            "Universiti Malaysia Sabah (UMS)",
            "Universiti Pendidikan Sultan Idris (UPSI)",
            "Universiti Sains Islam Malaysia (USIM)",
            "Universiti Teknikal Malaysia Melaka (UTeM)",
            "Universiti Tun Hussein Onn Malaysia (UTHM)",
            "Universiti Malaysia Pahang Al-Sultan Abdullah (UMPSA)",
            "Universiti Malaysia Perlis (UniMAP)",
            "Universiti Sultan Zainal Abidin (UniSZA)",
            "Universiti Malaysia Kelantan (UMK)",
            "Universiti Pertahanan Nasional Malaysia (UPNM)",
            "Taylor's University",
            "Sunway University",
            "Monash University Malaysia",
            "UCSI University",
            "Multimedia University (MMU)",
            "Universiti Tenaga Nasional (UNITEN)",
            "Universiti Teknologi PETRONAS (UTP)",
            "INTI International University",
            "Asia Pacific University (APU)",
            "Tunku Abdul Rahman University of Management and Technology (TAR UMT)",
            "Universiti Tunku Abdul Rahman (UTAR)",
            "Other Malaysian University / College"
    );

    public static final List<String> EXPENSE_CATEGORIES = Arrays.asList(
            "Food & Dining",
            "Transport",
            "Housing & Rent",
            "Groceries",
            "Utilities & Data",
            "Education",
            "Health",
            "Shopping",
            "Entertainment",
            "Other"
    );

    public static final List<String> PAYMENT_METHODS = Arrays.asList(
            "E-Wallet",
            "Cash",
            "Bank Transfer",
            "Debit Card",
            "Credit Card"
    );

    private FundFlowFormatters() {}

    public static String formatMoney(double amount, String currency) {
        String cur = (currency == null || currency.trim().isEmpty()) ? "MYR" : currency.trim().toUpperCase(Locale.ROOT);
        String symbol;
        switch (cur) {
            case "MYR":
            case "RM":
                symbol = "RM";
                break;
            case "USD":
                symbol = "$";
                break;
            case "SGD":
                symbol = "S$";
                break;
            case "EUR":
                symbol = "€";
                break;
            case "GBP":
                symbol = "£";
                break;
            default:
                symbol = cur + " ";
                break;
        }
        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.US);
        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);
        String prefix = amount < 0 ? "-" + symbol + " " : symbol + " ";
        return prefix + formatter.format(Math.abs(amount));
    }

    public static String formatShortDate(long millis) {
        if (millis <= 0L) return "-";
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatShortDate(Date date) {
        if (date == null) return "-";
        return formatShortDate(date.getTime());
    }

    public static String formatMonthLabel(String periodKey) {
        if (periodKey == null || periodKey.isEmpty()) return "";
        try {
            Date parsed = new SimpleDateFormat("yyyy-MM", Locale.US).parse(periodKey);
            if (parsed == null) return periodKey;
            return new SimpleDateFormat("MMM", Locale.US).format(parsed);
        } catch (Exception e) {
            return periodKey;
        }
    }

    public static String currentPeriodKey() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    public static String periodKeyOf(long millis) {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date(millis));
    }

    public static long startOfCurrentMonthMillis() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static String toSafeDocId(String raw) {
        if (raw == null) return "doc";
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        if (cleaned.isEmpty()) return "doc";
        return cleaned.length() > 100 ? cleaned.substring(0, 100) : cleaned;
    }
}
