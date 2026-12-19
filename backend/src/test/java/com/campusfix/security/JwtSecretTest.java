package com.campusfix.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class JwtSecretTest {

    private static final String OLD_PUBLIC_FALLBACK =
            "dev-only-secret-change-me-dev-only-secret-0123456789";

    private static int byteLength(String secret) {
        return secret.getBytes(StandardCharsets.UTF_8).length;
    }

    @Test
    public void resolve_missingSecret_generatesOneLongEnoughToSign() {
        assertTrue(byteLength(JwtSecret.resolve(null)) >= 32);
        assertTrue(byteLength(JwtSecret.resolve("")) >= 32);
        assertTrue(byteLength(JwtSecret.resolve("   ")) >= 32);
    }

    @Test
    public void resolve_missingSecret_givesADifferentSecretEachTime() {
        assertNotEquals(JwtSecret.resolve(""), JwtSecret.resolve(""));
    }

    @Test
    public void resolve_missingSecret_neverUsesThePublicFallback() {
        assertNotEquals(OLD_PUBLIC_FALLBACK, JwtSecret.resolve(""));
    }

    @Test
    public void resolve_secretOf32Bytes_isUsedAsGiven() {
        String secret = "0123456789abcdef0123456789abcdef";

        assertEquals(secret, JwtSecret.resolve(secret));
    }

    @Test
    public void resolve_secretOf31Bytes_isRefusedWithAClearMessage() {
        try {
            JwtSecret.resolve("0123456789abcdef0123456789abcde");
            fail("a 31-byte secret must be refused");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("JWT_SECRET"));
        }
    }
}