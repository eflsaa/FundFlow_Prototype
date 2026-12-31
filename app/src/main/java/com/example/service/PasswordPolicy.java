package com.example.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared strong-password validation policy for Users, Financial Consultants, and Operations Officers.
 * Requires minimum 8 characters with uppercase, lowercase, digit, and special character.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    private PasswordPolicy() {}

    public static boolean hasMinLength(String password) {
        return password != null && password.length() >= MIN_LENGTH;
    }

    public static boolean hasUppercase(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isUpperCase(password.charAt(i))) return true;
        }
        return false;
    }

    public static boolean hasLowercase(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isLowerCase(password.charAt(i))) return true;
        }
        return false;
    }

    public static boolean hasDigit(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            if (Character.isDigit(password.charAt(i))) return true;
        }
        return false;
    }

    public static boolean hasSpecialChar(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) return true;
        }
        return false;
    }

    public static boolean isStrong(String password) {
        return hasMinLength(password)
                && hasUppercase(password)
                && hasLowercase(password)
                && hasDigit(password)
                && hasSpecialChar(password);
    }

    public static List<String> getMissingRequirements(String password) {
        List<String> missing = new ArrayList<>();
        if (!hasMinLength(password)) missing.add("at least 8 characters");
        if (!hasUppercase(password)) missing.add("an uppercase letter (A-Z)");
        if (!hasLowercase(password)) missing.add("a lowercase letter (a-z)");
        if (!hasDigit(password)) missing.add("a number (0-9)");
        if (!hasSpecialChar(password)) missing.add("a special character (e.g., #, !, @, $)");
        return missing;
    }
}
