package com.campusfix.security;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.campusfix.entity.Role;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.Test;

public class JwtServiceInvalidTokenTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private final JwtService jwt = new JwtService(SECRET, 60);

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void isValid_emptyString_returnsFalse() {
        assertFalse(jwt.isValid(""));
    }

    @Test
    public void isValid_nullToken_returnsFalse() {
        assertFalse(jwt.isValid(null));
    }

    @Test
    public void isValid_payloadChangedAfterSigning_returnsFalse() {
        String[] parts = jwt.generateToken(1L, Role.STUDENT).split("\\.");
        String forged = parts[0] + "." + encode("{\"sub\":\"1\",\"role\":\"ADMIN\"}")
                + "." + parts[2];

        assertFalse(jwt.isValid(forged));
    }

    @Test
    public void isValid_unsignedToken_returnsFalse() {
        String unsigned = encode("{\"alg\":\"none\"}") + "."
                + encode("{\"sub\":\"1\",\"role\":\"ADMIN\"}") + ".";

        assertFalse(jwt.isValid(unsigned));
    }

    @Test
    public void isValid_truncatedToken_returnsFalse() {
        String token = jwt.generateToken(1L, Role.STUDENT);

        assertFalse(jwt.isValid(token.substring(0, token.length() - 5)));
    }

    @Test
    public void getUserId_expiredToken_throws() {
        JwtService expired = new JwtService(SECRET, -1);
        String token = expired.generateToken(1L, Role.STUDENT);

        assertThrows(JwtException.class, () -> expired.getUserId(token));
    }
}