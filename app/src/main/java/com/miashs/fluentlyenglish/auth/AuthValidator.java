package com.miashs.fluentlyenglish.auth;

import java.util.Locale;
import java.util.regex.Pattern;

public final class AuthValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
            Pattern.CASE_INSENSITIVE
    );

    public enum RegistrationError {
        NONE,
        EMPTY_FIELD,
        INVALID_EMAIL,
        INVALID_AGE,
        WEAK_PASSWORD,
        PASSWORD_MISMATCH,
        INVALID_LEVEL
    }

    public enum LoginError {
        NONE,
        EMPTY_EMAIL,
        EMPTY_PASSWORD,
        INVALID_EMAIL
    }

    private AuthValidator() {
    }

    public static RegistrationError validateRegistration(
            String name,
            String ageText,
            String email,
            char[] password,
            char[] confirmPassword,
            String level
    ) {
        if (isBlank(name) || isBlank(ageText) || isBlank(email)
                || password == null || password.length == 0
                || confirmPassword == null || confirmPassword.length == 0) {
            return RegistrationError.EMPTY_FIELD;
        }
        if (!isValidEmail(email)) {
            return RegistrationError.INVALID_EMAIL;
        }
        if (!isValidAge(ageText)) {
            return RegistrationError.INVALID_AGE;
        }
        if (password.length < 8) {
            return RegistrationError.WEAK_PASSWORD;
        }
        if (!matches(password, confirmPassword)) {
            return RegistrationError.PASSWORD_MISMATCH;
        }
        if (!isValidLevel(level)) {
            return RegistrationError.INVALID_LEVEL;
        }
        return RegistrationError.NONE;
    }

    public static LoginError validateLogin(String email, char[] password) {
        if (isBlank(email)) {
            return LoginError.EMPTY_EMAIL;
        }
        if (password == null || password.length == 0) {
            return LoginError.EMPTY_PASSWORD;
        }
        if (!isValidEmail(email)) {
            return LoginError.INVALID_EMAIL;
        }
        return LoginError.NONE;
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidAge(String ageText) {
        if (isBlank(ageText)) {
            return false;
        }
        try {
            int age = Integer.parseInt(ageText.trim());
            return age >= 5 && age <= 120;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    public static boolean isValidLevel(String level) {
        if (level == null) {
            return false;
        }
        String normalizedLevel = level.trim().toUpperCase(Locale.ROOT);
        return normalizedLevel.equals("A1")
                || normalizedLevel.equals("A2")
                || normalizedLevel.equals("B1")
                || normalizedLevel.equals("B2");
    }

    private static boolean matches(char[] first, char[] second) {
        if (first.length != second.length) {
            return false;
        }
        int difference = 0;
        for (int i = 0; i < first.length; i++) {
            difference |= first[i] ^ second[i];
        }
        return difference == 0;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
