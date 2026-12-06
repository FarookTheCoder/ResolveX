package com.supporthub.validation;

import java.nio.charset.StandardCharsets;

/**
 * Shared password validation for BCrypt-backed account credentials.
 */
public final class PasswordRules {

    private static final int MINIMUM_CHARACTERS = 8;
    private static final int MAXIMUM_BCRYPT_BYTES = 72;

    private PasswordRules() {
    }

    public static void validate(String password) {

        if (password == null || password.length() < MINIMUM_CHARACTERS) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength > MAXIMUM_BCRYPT_BYTES) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 bytes when encoded as UTF-8.");
        }
    }
}
