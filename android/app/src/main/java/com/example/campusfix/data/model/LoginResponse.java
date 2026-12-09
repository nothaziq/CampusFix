package com.example.campusfix.data.model;

/** Reply of a successful login. */
public class LoginResponse {
    public String token;
    public long expiresInSeconds;
    public long userId;
    public String fullName;
    public String role;
}