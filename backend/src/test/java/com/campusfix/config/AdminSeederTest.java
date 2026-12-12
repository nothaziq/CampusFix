package com.campusfix.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Role;
import com.campusfix.entity.User;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

public class AdminSeederTest {

    private static final String TEST_PASSWORD = "test-only-admin-pass";

    private UserRepository users;

    @Before
    public void setUp() {
        users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
    }

    private AdminSeeder seeder(String password) {
        return new AdminSeeder(users, new PasswordHasher(), " Admin@Example.edu ", password);
    }

    @Test
    public void seedAdmin_noAdminYet_createsAdminWithHashedPassword() {
        assertTrue(seeder(TEST_PASSWORD).seedAdmin());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertEquals(Role.ADMIN, saved.getValue().getRole());
        assertEquals("admin@example.edu", saved.getValue().getEmail());
        assertNotEquals(TEST_PASSWORD, saved.getValue().getPasswordHash());
    }

    @Test
    public void seedAdmin_adminAlreadyExists_createsNothing() {
        when(users.existsByEmail("admin@example.edu")).thenReturn(true);

        assertFalse(seeder(TEST_PASSWORD).seedAdmin());
        verify(users, never()).save(any(User.class));
    }

    @Test
    public void seedAdmin_noPasswordSet_createsNothing() {
        assertFalse(seeder("").seedAdmin());
        verify(users, never()).save(any(User.class));
    }
}
