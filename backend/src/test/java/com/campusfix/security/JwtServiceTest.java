package com.campusfix.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.Role;
import org.junit.Test;

public class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";
    private static final String OTHER_SECRET = "other-secret-other-secret-other-secret-9";

    @Test
    public void generateToken_validUser_tokenCarriesIdAndRole() {
        JwtService jwt = new JwtService(SECRET, 60);

        String token = jwt.generateToken(7L, Role.STAFF);

        assertEquals(Long.valueOf(7L), jwt.getUserId(token));
        assertEquals(Role.STAFF, jwt.getRole(token));
    }

    @Test
    public void isValid_freshToken_returnsTrue() {
        JwtService jwt = new JwtService(SECRET, 60);

        assertTrue(jwt.isValid(jwt.generateToken(1L, Role.STUDENT)));
    }

    @Test
    public void isValid_tokenSignedWithOtherSecret_returnsFalse() {
        String forged = new JwtService(OTHER_SECRET, 60).generateToken(1L, Role.ADMIN);

        assertFalse(new JwtService(SECRET, 60).isValid(forged));
    }

    @Test
    public void isValid_expiredToken_returnsFalse() {
        JwtService jwt = new JwtService(SECRET, -1);

        assertFalse(jwt.isValid(jwt.generateToken(1L, Role.STUDENT)));
    }

    @Test
    public void isValid_garbageText_returnsFalse() {
        assertFalse(new JwtService(SECRET, 60).isValid("not-a-token"));
    }
}