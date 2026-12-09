package com.campusfix.security;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    public void hash_validPassword_differsFromRawPassword() {
        assertNotEquals("Secret123", hasher.hash("Secret123"));
    }

    @Test
    public void hash_samePasswordTwice_givesDifferentHashes() {
        assertNotEquals(hasher.hash("Secret123"), hasher.hash("Secret123"));
    }

    @Test
    public void matches_correctPassword_returnsTrue() {
        String stored = hasher.hash("Secret123");

        assertTrue(hasher.matches("Secret123", stored));
    }

    @Test
    public void matches_wrongPassword_returnsFalse() {
        String stored = hasher.hash("Secret123");

        assertFalse(hasher.matches("Wrong456", stored));
    }
}