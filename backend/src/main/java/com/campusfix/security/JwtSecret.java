package com.campusfix.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Decides which secret signs the login tokens. There is no default value in the source,
 * because a secret that is public in the repository lets anyone forge an admin token.
 */
public final class JwtSecret {

    private static final Logger LOG = LoggerFactory.getLogger(JwtSecret.class);
    private static final int MIN_BYTES = 32;
    private static final int GENERATED_BYTES = 48;

    private JwtSecret() {
    }

    /**
     * Returns the secret to sign tokens with. A secret that was configured is checked for
     * length and used as given. When none was configured, a random one is generated, so
     * logins stop working after a restart until JWT_SECRET is set.
     *
     * @param configured the value of JWT_SECRET, null or blank when it is not set
     * @return the secret, at least 32 bytes long
     * @throws IllegalStateException if a configured secret is shorter than 32 bytes
     */
    public static String resolve(String configured) {
        if (configured == null || configured.isBlank()) {
            byte[] random = new byte[GENERATED_BYTES];
            new SecureRandom().nextBytes(random);
            LOG.warn("JWT_SECRET is not set. Using a random secret for this run: everyone must"
                    + " log in again after a restart. Set JWT_SECRET outside development.");
            return Base64.getEncoder().encodeToString(random);
        }
        if (configured.getBytes(StandardCharsets.UTF_8).length < MIN_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least " + MIN_BYTES + " bytes long");
        }
        return configured;
    }
}