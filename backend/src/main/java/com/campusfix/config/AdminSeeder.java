package com.campusfix.config;

import com.campusfix.entity.Role;
import com.campusfix.entity.User;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin account when the backend starts (decision 4: one admin is seeded,
 * and only admins create other staff and admin accounts). The email and password come from
 * the ADMIN_EMAIL and ADMIN_PASSWORD environment variables, so no password is in the code.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int TOP_ADMIN_LEVEL = 1;

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final String email;
    private final String password;

    /**
     * @param users          where the admin is saved
     * @param passwordHasher hashes the admin password
     * @param email          the admin's login email
     * @param password       the admin's password; blank means "do not seed"
     */
    public AdminSeeder(UserRepository users, PasswordHasher passwordHasher,
                       @Value("${campusfix.admin.email}") String email,
                       @Value("${campusfix.admin.password}") String password) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.email = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedAdmin();
    }

    /**
     * Creates the admin unless one with this email already exists or no password is set.
     *
     * @return true if an admin was created
     */
    public boolean seedAdmin() {
        if (users.existsByEmail(email)) {
            log.info("Admin {} already exists, nothing to seed", email);
            return false;
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD is not set (or shorter than {} characters), "
                    + "so no admin account was created", MIN_PASSWORD_LENGTH);
            return false;
        }
        NewUserData data = new NewUserData("Campus Admin", email, passwordHasher.hash(password),
                null, null, 0, null, null, TOP_ADMIN_LEVEL);
        User admin = users.save(UserFactory.create(Role.ADMIN, data));
        log.info("Seeded admin account {} (id {})", email, admin.getUserId());
        return true;
    }
}
