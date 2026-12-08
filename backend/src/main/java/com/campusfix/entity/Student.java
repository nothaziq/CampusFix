package com.campusfix.entity;

import jakarta.persistence.Entity;

/** Reporter of issues. */
@Entity
public class Student extends User {

    private String studentId;
    private String program;
    private int semester;

    protected Student() {
    }

    public Student(String fullName, String email, String passwordHash,
                   String studentId, String program, int semester) {
        super(fullName, email, passwordHash);
        this.studentId = studentId;
        this.program = program;
        this.semester = semester;
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    public String getStudentId() { return studentId; }
    public String getProgram() { return program; }
    public int getSemester() { return semester; }
}