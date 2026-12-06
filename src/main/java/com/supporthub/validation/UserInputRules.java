package com.supporthub.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Shared server-side validation for user profile and account fields.
 */
public final class UserInputRules {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MAX_SKILLS_LENGTH = 1000;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@"
            + "[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?"
            + "(?:\\.[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?)+$",
            Pattern.CASE_INSENSITIVE);

    private UserInputRules() {
    }

    public static String normalizeFullName(String fullName) {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        String normalized = fullName.trim();

        if (normalized.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Full name cannot exceed 100 characters.");
        }

        return normalized;
    }

    public static String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email address is required.");
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.length() > MAX_EMAIL_LENGTH
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address (maximum 254 characters).");
        }

        return normalized;
    }

    public static String normalizeSkills(String skills) {

        if (skills == null || skills.isBlank()) {
            return null;
        }

        String normalized = skills.trim();

        if (normalized.length() > MAX_SKILLS_LENGTH) {
            throw new IllegalArgumentException(
                    "Skills cannot exceed 1000 characters.");
        }

        return normalized;
    }
}
