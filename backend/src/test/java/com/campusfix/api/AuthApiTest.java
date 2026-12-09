package com.campusfix.api;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfix.control.AuthController;
import com.campusfix.dto.LoginRequest;
import com.campusfix.dto.LoginResponse;
import com.campusfix.dto.RegisterRequest;
import com.campusfix.dto.RegisteredUser;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class AuthApiTest {

    private AuthController auth;
    private AuthApi api;

    @Before
    public void setUp() {
        auth = mock(AuthController.class);
        api = new AuthApi(auth);
    }

    @Test
    public void register_validRequest_answers201WithTheNewUser() {
        RegisterRequest request = new RegisterRequest("Ayesha Khan", "ayesha@example.edu",
                "Str0ngPass", "242001", "BSSE", 5);
        RegisteredUser created = new RegisteredUser(12L, "ayesha@example.edu", "STUDENT");
        when(auth.register(request)).thenReturn(created);

        ResponseEntity<RegisteredUser> response = api.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(created, response.getBody());
    }

    @Test
    public void login_validRequest_returnsTheLoginResponse() {
        LoginRequest request = new LoginRequest("ayesha@example.edu", "Str0ngPass");
        LoginResponse expected = new LoginResponse("token", 86400L, 12L, "Ayesha Khan", "STUDENT");
        when(auth.login(request)).thenReturn(expected);

        assertEquals(expected, api.login(request));
    }
}