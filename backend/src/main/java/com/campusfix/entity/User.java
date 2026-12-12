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

    protected User() {
    }

    protected User(String fullName, String email, String passwordHash) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /** @return the role of this user, stated by each subclass */
    public abstract Role getRole();

    public void updateProfile(String name, String phone) {
        this.fullName = name;
        this.phone = phone;
    }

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

    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = failedLoginAttempts;
    }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }
}