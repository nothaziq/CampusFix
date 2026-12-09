package com.campusfix.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Hashes and checks passwords with salted BCrypt. */
public class PasswordHasher {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * Turns a raw password into a salted BCrypt hash.
     *
     * @param rawPassword the password typed by the user
     * @return the hash to store; never equal to the raw password
     */
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /**
     * Checks a raw password against a stored BCrypt hash.
     *
     * @param rawPassword the password typed by the user
     * @param storedHash the value saved earlier by {@link #hash(String)}
     * @return true if they match
     */
    public boolean matches(String rawPassword, String storedHash) {
        return encoder.matches(rawPassword, storedHash);
    }
}