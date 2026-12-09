package com.example.campusfix.data.model;

/** Body of POST api/auth/register. */
public class RegisterRequest {
    public final String fullName;
    public final String email;
    public final String password;
    public final String studentId;
    public final String program;
    public final int semester;

    public RegisterRequest(String fullName, String email, String password,
                           String studentId, String program, int semester) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.studentId = studentId;
        this.program = program;
        this.semester = semester;
    }
}