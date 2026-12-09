package com.example.campusfix.ui.auth;

import static org.junit.Assert.assertEquals;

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
}