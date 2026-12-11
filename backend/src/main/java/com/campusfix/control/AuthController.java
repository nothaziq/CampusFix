package com.campusfix.control;

import com.campusfix.dto.LoginRequest;
import com.campusfix.dto.LoginResponse;
import com.campusfix.dto.RegisterRequest;
import com.campusfix.dto.RegisteredUser;
import com.campusfix.entity.Role;
import com.campusfix.entity.User;
import com.campusfix.exception.AccountLockedException;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.exception.ValidationException;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.JwtService;
import com.campusfix.security.PasswordHasher;
import java.time.LocalDateTime;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Registers students, checks credentials and issues tokens. */
@Service
public class AuthController {

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);
    private static final String UNIVERSITY_DOMAIN = "@example.edu";
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int SECONDS_PER_MINUTE = 60;

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final JwtService jwtService;
    private final long tokenExpiryMinutes;

    public AuthController(UserRepository users,
                          PasswordHasher passwordHasher,
                          JwtService jwtService,
                          @Value("${campusfix.jwt.expiry-minutes}") long tokenExpiryMinutes) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.jwtService = jwtService;
        this.tokenExpiryMinutes = tokenExpiryMinutes;
    }

    /**
     * Creates a Student account. Public registration never creates staff or admins.
     *
     * @param request the registration form
     * @return the new account
     * @throws ValidationException if the email or password is not acceptable
     */
    public RegisteredUser register(RegisterRequest request) {
        requireText("fullName", request.fullName(), "Full name is required");
        requireText("studentId", request.studentId(), "Student ID is required");
        String email = normalize(request.email());
        if (!email.endsWith(UNIVERSITY_DOMAIN)) {
            throw new ValidationException("email", "Use your " + UNIVERSITY_DOMAIN
                    + " university email");
        }
        String password = request.password();
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("password",
                    "Use at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (users.existsByEmail(email)) {
            throw new ValidationException("email", "This email is already registered");
        }
        NewUserData data = new NewUserData(request.fullName(), email,
                passwordHasher.hash(password), request.studentId(), request.program(),
                request.semester() == null ? 0 : request.semester(), null, null, 0);
        User saved = users.save(UserFactory.create(Role.STUDENT, data));
        LOG.info("Registered student {}", saved.getUserId());
        return new RegisteredUser(saved.getUserId(), saved.getEmail(), saved.getRole().name());
    }

    /**
     * Checks the credentials and issues a token. Five wrong passwords in a row lock
     * the account for 15 minutes, and a locked account is refused even with the right
     * password.
     *
     * @param request the login form
     * @return the token and basic user details
     * @throws InvalidCredentialsException if the email, password or account is wrong
     * @throws AccountLockedException if the account is locked
     */
    public LoginResponse login(LoginRequest request) {
        LocalDateTime now = LocalDateTime.now();
        User user = users.findByEmail(normalize(request.email()))
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
        if (user.isLockedAt(now)) {
            LOG.warn("Login refused for user {}: account is locked", user.getUserId());
            throw new AccountLockedException("Too many failed attempts. Try again in "
                    + User.LOCK_MINUTES + " minutes.");
        }
        boolean passwordOk = request.password() != null
                && passwordHasher.matches(request.password(), user.getPasswordHash());
        if (!passwordOk) {
            user.registerFailedLogin(now);
            users.save(user);
        }
        if (!passwordOk || !user.isActive()) {
            LOG.warn("Failed login for user {}", user.getUserId());
            throw new InvalidCredentialsException("Invalid email or password");
        }
        if (user.getFailedLoginAttempts() > 0) {
            user.resetLoginFailures();
            users.save(user);
        }
        String token = jwtService.generateToken(user.getUserId(), user.getRole());
        LOG.info("User {} logged in", user.getUserId());
        return new LoginResponse(token, tokenExpiryMinutes * SECONDS_PER_MINUTE,
                user.getUserId(), user.getFullName(), user.getRole().name());
    }
    private void requireText(String field, String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, message);
        }
    }
    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}