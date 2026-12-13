package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Abstract base for every person who logs in. */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {

    /** Failed logins in a row that lock the account. */
    public static final int MAX_FAILED_LOGINS = 5;

    /** How long a locked account stays locked. */
    public static final long LOCK_MINUTES = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    protected String passwordHash;

    private String phone;

    private boolean active = true;

    private LocalDateTime createdAt = LocalDateTime.now();

    private String fcmToken;

    private int failedLoginAttempts;

    private LocalDateTime lockedUntil;

    /** Needed by JPA. Not for application code. */
    protected User() {
    }

    /**
     * Sets the details every user has. Called by the subclasses.
     *
     * @param fullName the user's full name
     * @param email the login email, unique across all users
     * @param passwordHash the already hashed password, never the plain text
     */
    protected User(String fullName, String email, String passwordHash) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /** @return the role of this user, stated by each subclass */
    public abstract Role getRole();

    /**
     * Changes the name and phone number shown on the profile.
     *
     * @param name the new full name
     * @param phone the new phone number, may be null
     */
    public void updateProfile(String name, String phone) {
        this.fullName = name;
        this.phone = phone;
    }

    /** Marks the account as inactive. The user can no longer log in. */
    public void deactivate() {
        this.active = false;
    }

    /**
     * Tells whether logins are refused at the given moment.
     *
     * @param now the time to check
     * @return true while the lock has not yet run out
     */
    public boolean isLockedAt(LocalDateTime now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /**
     * Counts one wrong password. The fifth in a row locks the account for LOCK_MINUTES.
     * If an earlier lock has already run out, counting starts again from one.
     *
     * @param now the time of the failed attempt
     * @throws IllegalArgumentException if now is null
     */
    public void registerFailedLogin(LocalDateTime now) {
        if (now == null) {
            throw new IllegalArgumentException("now must not be null");
        }
        if (lockedUntil != null && !now.isBefore(lockedUntil)) {
            failedLoginAttempts = 0;
            lockedUntil = null;
        }
        failedLoginAttempts++;
        if (failedLoginAttempts >= MAX_FAILED_LOGINS) {
            lockedUntil = now.plusMinutes(LOCK_MINUTES);
        }
    }

    /** Forgets earlier failures, after a successful login. */
    public void resetLoginFailures() {
        failedLoginAttempts = 0;
        lockedUntil = null;
    }

    /** @return the database id, or null until the user has been saved */
    public Long getUserId() { return userId; }

    /** @return the user's full name */
    public String getFullName() { return fullName; }

    /** @return the login email */
    public String getEmail() { return email; }

    /** @return the hashed password; the plain password is never stored */
    public String getPasswordHash() { return passwordHash; }

    /** @return the phone number, or null if none was given */
    public String getPhone() { return phone; }

    /** @return true while the account may log in */
    public boolean isActive() { return active; }

    /** @return when the account was created */
    public LocalDateTime getCreatedAt() { return createdAt; }

    /** @return the Firebase push token of the user's phone, or null if none is registered */
    public String getFcmToken() { return fcmToken; }

    /** @param fcmToken the Firebase push token of the user's phone */
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }

    /** @return the number of wrong passwords in a row */
    public int getFailedLoginAttempts() { return failedLoginAttempts; }

    /** @param failedLoginAttempts the new count of wrong passwords in a row */
    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = failedLoginAttempts;
    }

    /** @return when the lock ends, or null if the account is not locked */
    public LocalDateTime getLockedUntil() { return lockedUntil; }

    /** @param lockedUntil when the lock ends, or null to unlock the account */
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }
}