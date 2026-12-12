package com.campusfix.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;

public class UserLockoutTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 12, 10, 0);

    private User user;

    @Before
    public void setUp() {
        user = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
    }

    private void failTimes(int times, LocalDateTime when) {
        for (int i = 0; i < times; i++) {
            user.registerFailedLogin(when);
        }
    }

    @Test
    public void fourFailures_doNotLockTheAccount() {
        failTimes(4, NOW);

        assertFalse(user.isLockedAt(NOW));
        assertEquals(4, user.getFailedLoginAttempts());
    }

    @Test
    public void fifthFailure_locksTheAccountForFifteenMinutes() {
        failTimes(5, NOW);

        assertTrue(user.isLockedAt(NOW));
        assertTrue(user.isLockedAt(NOW.plusMinutes(14).plusSeconds(59)));
        assertFalse(user.isLockedAt(NOW.plusMinutes(15)));
    }

    @Test
    public void failureAfterTheLockExpired_startsCountingAgainFromOne() {
        failTimes(5, NOW);
        LocalDateTime later = NOW.plusMinutes(16);

        user.registerFailedLogin(later);

        assertEquals(1, user.getFailedLoginAttempts());
        assertFalse(user.isLockedAt(later));
    }

    @Test
    public void resetLoginFailures_clearsTheCounter() {
        failTimes(3, NOW);

        user.resetLoginFailures();

        assertEquals(0, user.getFailedLoginAttempts());
    }

    @Test(expected = IllegalArgumentException.class)
    public void registerFailedLogin_nullTime_throwsIllegalArgument() {
        user.registerFailedLogin(null);
    }
}