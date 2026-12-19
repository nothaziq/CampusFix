package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

public class AuthControllerTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private UserRepository users;
    private PasswordHasher hasher;
    private JwtService jwt;
    private AuthController auth;

    @Before
    public void setUp() {
        users = mock(UserRepository.class);
        hasher = new PasswordHasher();
        jwt = new JwtService(SECRET, 1440);
        auth = new AuthController(users, hasher, jwt, 1440);
    }

    private RegisterRequest registerRequest(String email, String password) {
        return new RegisterRequest("Ayesha Khan", email, password, "242001", "BSSE", 5);
    }

    private User storedStudent(String rawPassword) {
        NewUserData data = new NewUserData("Ayesha Khan", "ayesha@example.edu",
                hasher.hash(rawPassword), "242001", "BSSE", 5, null, null, 0);
        User student = UserFactory.create(Role.STUDENT, data);
        ReflectionTestUtils.setField(student, "userId", 12L);
        when(users.findByEmail("ayesha@example.edu")).thenReturn(Optional.of(student));
        return student;
    }

    @Test
    public void register_validStudent_savesHashedPasswordAndReturnsStudentRole() {
        when(users.existsByEmail("ayesha@example.edu")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        RegisteredUser result = auth.register(registerRequest("Ayesha@Example.edu", "Str0ngPass"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertEquals("STUDENT", result.role());
        assertEquals("ayesha@example.edu", result.email());
        assertNotEquals("Str0ngPass", saved.getValue().getPasswordHash());
        assertTrue(hasher.matches("Str0ngPass", saved.getValue().getPasswordHash()));
    }

    @Test
    public void register_missingSemester_defaultsToZero() {
        when(users.existsByEmail("ayesha@example.edu")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        RegisterRequest noSemester = new RegisterRequest(
                "Ayesha Khan", "ayesha@example.edu", "Str0ngPass", "242001", null, null);

        RegisteredUser result = auth.register(noSemester);

        assertEquals("STUDENT", result.role());
    }

    @Test
    public void register_nonUniversityEmail_rejectsEmailField() {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register(registerRequest("ayesha@gmail.com", "Str0ngPass")));

        assertEquals("email", ex.getField());
    }

    @Test
    public void register_shortPassword_rejectsPasswordField() {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register(registerRequest("ayesha@example.edu", "short")));

        assertEquals("password", ex.getField());
    }

    @Test
    public void register_existingEmail_rejectsEmailField() {
        when(users.existsByEmail("ayesha@example.edu")).thenReturn(true);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register(registerRequest("ayesha@example.edu", "Str0ngPass")));

        assertEquals("email", ex.getField());
    }

    @Test
    public void register_blankFullName_rejectsFullNameField() {
        RegisterRequest request = new RegisterRequest(" ", "ayesha@example.edu",
                "Str0ngPass", "242001", "BSSE", 5);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> auth.register(request));

        assertEquals("fullName", ex.getField());
    }

    @Test
    public void login_correctPassword_returnsValidTokenWithRoleAndId() {
        storedStudent("Str0ngPass");

        LoginResponse result = auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass"));

        assertTrue(jwt.isValid(result.token()));
        assertEquals(Role.STUDENT, jwt.getRole(result.token()));
        assertEquals(Long.valueOf(12L), jwt.getUserId(result.token()));
        assertEquals(86400L, result.expiresInSeconds());
        assertEquals("STUDENT", result.role());
    }

    @Test
    public void login_wrongPassword_throwsInvalidCredentials() {
        storedStudent("Str0ngPass");

        assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("ayesha@example.edu", "Wrong456")));
    }

    @Test
    public void login_unknownEmail_throwsInvalidCredentials() {
        when(users.findByEmail("nobody@example.edu")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("nobody@example.edu", "Str0ngPass")));
    }

    @Test
    public void login_deactivatedAccount_throwsInvalidCredentials() {
        storedStudent("Str0ngPass").deactivate();

        assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass")));
    }

    private void failLogin(String email, int times) {
        for (int i = 0; i < times; i++) {
            assertThrows(InvalidCredentialsException.class,
                    () -> auth.login(new LoginRequest(email, "Wrong456")));
        }
    }

    @Test
    public void login_fifthWrongPassword_saysTheAccountIsLocked() {
        storedStudent("Str0ngPass");
        failLogin("ayesha@example.edu", 4);

        assertThrows(AccountLockedException.class,
                () -> auth.login(new LoginRequest("ayesha@example.edu", "Wrong456")));
    }

    @Test
    public void login_afterTheLock_theCorrectPasswordIsStillRefused() {
        storedStudent("Str0ngPass");
        failLogin("ayesha@example.edu", 4);
        assertThrows(AccountLockedException.class,
                () -> auth.login(new LoginRequest("ayesha@example.edu", "Wrong456")));

        assertThrows(AccountLockedException.class,
                () -> auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass")));
    }

    @Test
    public void login_fourWrongPasswordsThenTheCorrectOne_stillSignsIn() {
        storedStudent("Str0ngPass");
        failLogin("ayesha@example.edu", 4);

        LoginResponse result = auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass"));

        assertTrue(jwt.isValid(result.token()));
    }

    @Test
    public void login_successfulLogin_resetsTheFailureCount() {
        User student = storedStudent("Str0ngPass");
        failLogin("ayesha@example.edu", 4);
        auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass"));

        assertEquals(0, student.getFailedLoginAttempts());

        failLogin("ayesha@example.edu", 4);
        LoginResponse result = auth.login(new LoginRequest("ayesha@example.edu", "Str0ngPass"));
        assertTrue(jwt.isValid(result.token()));
    }

    @Test
    public void login_wrongPassword_savesTheUpdatedFailureCount() {
        User student = storedStudent("Str0ngPass");

        failLogin("ayesha@example.edu", 1);

        assertEquals(1, student.getFailedLoginAttempts());
        verify(users).save(student);
    }

}