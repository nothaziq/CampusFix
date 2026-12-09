package com.example.campusfix.ui.auth;

import java.util.Locale;

/** Checks what the user typed on the auth screens. Pure Java, so it is easy to test. */
public final class AuthValidator {

    /** Every student email must end with this. */
    public static final String UNIVERSITY_DOMAIN = "@example.edu";

    /** Shortest password the backend accepts. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /** What is wrong with an email, if anything. */
    public enum EmailProblem { NONE, EMPTY, INVALID, NOT_UNIVERSITY }

    /** What is wrong with a password, if anything. */
    public enum PasswordProblem { NONE, EMPTY, TOO_SHORT }

    private AuthValidator() {
    }

    /**
     * Checks the email typed on the login screen.
     *
     * @param email the text from the email field, may be null
     * @return NONE if it is acceptable
     */
    public static EmailProblem checkLoginEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return EmailProblem.EMPTY;
        }
        if (!email.contains("@")) {
            return EmailProblem.INVALID;
        }
        return EmailProblem.NONE;
    }

    /**
     * Checks the password typed on the login screen.
     *
     * @param password the text from the password field, may be null
     * @return NONE if it is acceptable
     */
    public static PasswordProblem checkLoginPassword(String password) {
        if (password == null || password.isEmpty()) {
            return PasswordProblem.EMPTY;
        }
        return PasswordProblem.NONE;
    }

    /**
     * Checks that a required text field is not empty.
     *
     * @param value the text, may be null
     * @return true if it is null or only spaces
     */
    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * Checks the email typed on the registration screen. It must be a university address.
     *
     * @param email the text from the email field, may be null
     * @return NONE if it is acceptable
     */
    public static EmailProblem checkRegisterEmail(String email) {
        if (isBlank(email)) {
            return EmailProblem.EMPTY;
        }
        String lower = email.trim().toLowerCase(Locale.ROOT);
        if (!lower.endsWith(UNIVERSITY_DOMAIN)) {
            return EmailProblem.NOT_UNIVERSITY;
        }
        if (lower.length() == UNIVERSITY_DOMAIN.length()) {
            return EmailProblem.INVALID;
        }
        return EmailProblem.NONE;
    }

    /**
     * Checks the password chosen on the registration screen.
     *
     * @param password the text from the password field, may be null
     * @return NONE if it is acceptable
     */
    public static PasswordProblem checkRegisterPassword(String password) {
        if (password == null || password.isEmpty()) {
            return PasswordProblem.EMPTY;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return PasswordProblem.TOO_SHORT;
        }
        return PasswordProblem.NONE;
    }

    /**
     * Checks the "confirm password" field.
     *
     * @param password the chosen password
     * @param confirm the repeated password
     * @return true if both are the same
     */
    public static boolean passwordsMatch(String password, String confirm) {
        return password != null && password.equals(confirm);
    }
}