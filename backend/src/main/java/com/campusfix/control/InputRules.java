package com.campusfix.control;

import com.campusfix.exception.ValidationException;
import java.util.Locale;

/**
 * Input checks shared by every place that creates an account or reads a form, so each rule
 * (required text, the password length, how an email is compared) is written once.
 */
public final class InputRules {

    /** Shortest password accepted for any account. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /** Longest title, building, floor or room (the default database column size). */
    public static final int MAX_SHORT_TEXT = 255;

    /** Longest ticket description. */
    public static final int MAX_DESCRIPTION = 2000;

    /** Longest comment, resolution note, reopen reason or rejection reason. */
    public static final int MAX_NOTE = 1000;

    private InputRules() {
    }

    /**
     * Refuses a missing or blank value.
     *
     * @param field   the request field, reported back to the app
     * @param value   the value to check
     * @param message the message shown under the field
     * @throws ValidationException if the value is null or blank
     */
    public static void requireText(String field, String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, message);
        }
    }

    /**
     * Refuses text longer than the database column that stores it.
     *
     * @param field the request field, reported back to the app
     * @param value the value to check; null is accepted (use requireText for required fields)
     * @param max   the longest allowed length
     * @throws ValidationException if the value is longer than max
     */
    public static void requireMaxLength(String field, String value, int max) {
        if (value != null && value.length() > max) {
            throw new ValidationException(field, "Use at most " + max + " characters");
        }
    }

    /**
     * Refuses a password shorter than {@link #MIN_PASSWORD_LENGTH}.
     *
     * @param password the password to check
     * @throws ValidationException if it is missing or too short
     */
    public static void requirePassword(String password) {
        if (!isLongEnough(password)) {
            throw new ValidationException("password",
                    "Use at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    /**
     * @param password the password to check
     * @return true if it has at least {@link #MIN_PASSWORD_LENGTH} characters
     */
    public static boolean isLongEnough(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    /**
     * Brings an email to the form it is stored in: trimmed and lower case.
     *
     * @param email the email as typed; may be null
     * @return the normalised email, or an empty string for null
     */
    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
