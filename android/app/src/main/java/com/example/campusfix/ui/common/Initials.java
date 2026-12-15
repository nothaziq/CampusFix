package com.example.campusfix.ui.common;

import java.util.Locale;

/** Turns a person's full name into the initials shown in an avatar. */
public final class Initials {

    private Initials() {
    }

    /**
     * @param fullName the person's name, may be null or blank
     * @return the first letter of the first and last word in capitals, one letter for a
     *         single name, or "?" when there is no name
     */
    public static String of(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "?";
        }
        String[] words = fullName.trim().split("\\s+");
        String first = firstLetter(words[0]);
        return words.length == 1 ? first : first + firstLetter(words[words.length - 1]);
    }

    private static String firstLetter(String word) {
        return new String(Character.toChars(word.codePointAt(0))).toUpperCase(Locale.ROOT);
    }
}