package com.example.campusfix.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AuthValidatorTest {

    @Test
    public void checkLoginEmail_null_returnsEmpty() {
        assertEquals(AuthValidator.EmailProblem.EMPTY, AuthValidator.checkLoginEmail(null));
    }

    @Test
    public void checkLoginEmail_onlySpaces_returnsEmpty() {
        assertEquals(AuthValidator.EmailProblem.EMPTY, AuthValidator.checkLoginEmail("   "));
    }

    @Test
    public void checkLoginEmail_noAtSign_returnsInvalid() {
        assertEquals(AuthValidator.EmailProblem.INVALID,
                AuthValidator.checkLoginEmail("ayesha.example.edu"));
    }

    @Test
    public void checkLoginEmail_normalEmail_returnsNone() {
        assertEquals(AuthValidator.EmailProblem.NONE,
                AuthValidator.checkLoginEmail("ayesha@example.edu"));
    }

    @Test
    public void checkLoginPassword_empty_returnsEmpty() {
        assertEquals(AuthValidator.PasswordProblem.EMPTY, AuthValidator.checkLoginPassword(""));
    }

    @Test
    public void checkLoginPassword_null_returnsEmpty() {
        assertEquals(AuthValidator.PasswordProblem.EMPTY, AuthValidator.checkLoginPassword(null));
    }

    @Test
    public void checkLoginPassword_anyText_returnsNone() {
        assertEquals(AuthValidator.PasswordProblem.NONE,
                AuthValidator.checkLoginPassword("Str0ngPass"));
    }

    @Test
    public void checkRegisterEmail_empty_returnsEmpty() {
        assertEquals(AuthValidator.EmailProblem.EMPTY, AuthValidator.checkRegisterEmail(" "));
    }

    @Test
    public void checkRegisterEmail_otherDomain_returnsNotUniversity() {
        assertEquals(AuthValidator.EmailProblem.NOT_UNIVERSITY,
                AuthValidator.checkRegisterEmail("ayesha@gmail.com"));
    }

    @Test
    public void checkRegisterEmail_domainOnly_returnsInvalid() {
        assertEquals(AuthValidator.EmailProblem.INVALID,
                AuthValidator.checkRegisterEmail("@example.edu"));
    }

    @Test
    public void checkRegisterEmail_universityEmail_returnsNone() {
        assertEquals(AuthValidator.EmailProblem.NONE,
                AuthValidator.checkRegisterEmail("ayesha@example.edu"));
    }

    @Test
    public void checkRegisterEmail_upperCaseDomain_returnsNone() {
        assertEquals(AuthValidator.EmailProblem.NONE,
                AuthValidator.checkRegisterEmail("Ayesha@Example.EDU"));
    }

    @Test
    public void checkRegisterPassword_empty_returnsEmpty() {
        assertEquals(AuthValidator.PasswordProblem.EMPTY,
                AuthValidator.checkRegisterPassword(""));
    }

    @Test
    public void checkRegisterPassword_sevenCharacters_returnsTooShort() {
        assertEquals(AuthValidator.PasswordProblem.TOO_SHORT,
                AuthValidator.checkRegisterPassword("1234567"));
    }

    @Test
    public void checkRegisterPassword_eightCharacters_returnsNone() {
        assertEquals(AuthValidator.PasswordProblem.NONE,
                AuthValidator.checkRegisterPassword("12345678"));
    }

    @Test
    public void checkRegisterPassword_nineCharacters_returnsNone() {
        assertEquals(AuthValidator.PasswordProblem.NONE,
                AuthValidator.checkRegisterPassword("123456789"));
    }

    @Test
    public void passwordsMatch_samePassword_returnsTrue() {
        assertTrue(AuthValidator.passwordsMatch("Str0ngPass", "Str0ngPass"));
    }

    @Test
    public void passwordsMatch_differentPassword_returnsFalse() {
        assertFalse(AuthValidator.passwordsMatch("Str0ngPass", "Str0ngPass1"));
    }

    @Test
    public void passwordsMatch_nullConfirm_returnsFalse() {
        assertFalse(AuthValidator.passwordsMatch("Str0ngPass", null));
    }

    @Test
    public void isBlank_spacesOnly_returnsTrue() {
        assertTrue(AuthValidator.isBlank("   "));
    }

    @Test
    public void isBlank_text_returnsFalse() {
        assertFalse(AuthValidator.isBlank("Ayesha"));
    }
}