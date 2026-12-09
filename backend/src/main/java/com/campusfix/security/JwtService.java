package com.campusfix.security;

import com.campusfix.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Creates and checks the signed tokens that prove who a user is. */
public class JwtService {

    private static final Logger LOG = LoggerFactory.getLogger(JwtService.class);
    private static final String ROLE_CLAIM = "role";
    private static final long MILLIS_PER_MINUTE = 60_000L;

    private final SecretKey key;
    private final long expiryMinutes;

    /**
     * Creates the service.
     *
     * @param secret signing secret, at least 32 characters
     * @param expiryMinutes how long a token stays valid
     */
    public JwtService(String secret, long expiryMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMinutes = expiryMinutes;
    }

    /**
     * Creates a signed token for a user.
     *
     * @param userId the user's id
     * @param role the user's role
     * @return the token string
     */
    public String generateToken(Long userId, Role role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiryMinutes * MILLIS_PER_MINUTE))
                .signWith(key)
                .compact();
    }

    /**
     * Checks the signature and the expiry time.
     *
     * @param token the token from the request
     * @return true if the token is genuine and not expired
     */
    public boolean isValid(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            LOG.debug("Rejected token: {}", ex.getMessage());
            return false;
        }
    }

    /**
     * Reads the user id from a valid token.
     *
     * @param token a token that passed {@link #isValid(String)}
     * @return the user id
     */
    public Long getUserId(String token) {
        return Long.valueOf(parse(token).getSubject());
    }

    /**
     * Reads the role from a valid token.
     *
     * @param token a token that passed {@link #isValid(String)}
     * @return the role
     */
    public Role getRole(String token) {
        return Role.valueOf(parse(token).get(ROLE_CLAIM, String.class));
    }

    private Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}