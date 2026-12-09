package com.campusfix.api;

import com.campusfix.control.AuthController;
import com.campusfix.dto.LoginRequest;
import com.campusfix.dto.LoginResponse;
import com.campusfix.dto.RegisterRequest;
import com.campusfix.dto.RegisteredUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Thin REST layer for registration and login. All logic lives in AuthController. */
@RestController
@RequestMapping("/api/auth")
public class AuthApi {

    private final AuthController auth;

    public AuthApi(AuthController auth) {
        this.auth = auth;
    }

    /** Creates a student account and answers 201. */
    @PostMapping("/register")
    public ResponseEntity<RegisteredUser> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(request));
    }

    /** Checks the credentials and answers 200 with a token. */
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return auth.login(request);
    }
}