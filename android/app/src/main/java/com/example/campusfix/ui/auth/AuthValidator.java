package com.example.campusfix.ui.auth;

/** Checks what the user typed on the auth screens. Pure Java, so it is easy to test. */
public final class AuthValidator {

    /** What is wrong with an email, if anything. */
    public enum EmailProblem { NONE, EMPTY, INVALID }

    /** What is wrong with a password, if anything. */
    public enum PasswordProblem { NONE, EMPTY }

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
}