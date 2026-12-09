package com.campusfix.security;

/** Hashes and checks passwords. Skeleton: real BCrypt is added in the next commits. */
public class PasswordHasher {

    /**
     * Turns a raw password into a stored value.
     *
     * @param rawPassword the password typed by the user
     * @return the value to store
     */
    public String hash(String rawPassword) {
        return rawPassword;
    }

    /**
     * Checks a raw password against a stored value.
     *
     * @param rawPassword the password typed by the user
     * @param storedHash the value saved earlier by {@link #hash(String)}
     * @return true if they match
     */
    public boolean matches(String rawPassword, String storedHash) {
        return rawPassword.equals(storedHash);
    }
}