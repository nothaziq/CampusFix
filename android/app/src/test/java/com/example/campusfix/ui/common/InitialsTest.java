package com.example.campusfix.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class InitialsTest {

    @Test
    public void of_twoNames_usesBothFirstLetters() {
        assertEquals("MH", Initials.of("Muhammad Haziq"));
    }

    @Test
    public void of_threeNames_usesFirstAndLast() {
        assertEquals("MS", Initials.of("Muhammad Haziq Shahid"));
    }

    @Test
    public void of_extraSpacesAndLowerCase_isCleanedUp() {
        assertEquals("SK", Initials.of("  sana   khan  "));
    }

    @Test
    public void of_oneName_usesOneLetter() {
        assertEquals("A", Initials.of("Ali"));
    }

    @Test
    public void of_nullOrBlank_usesAQuestionMark() {
        assertEquals("?", Initials.of(null));
        assertEquals("?", Initials.of("   "));
    }
}