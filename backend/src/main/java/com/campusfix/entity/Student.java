package com.campusfix.entity;

import jakarta.persistence.Entity;

/** Reporter of issues. */
@Entity
public class Student extends User {

    private String studentId;
    private String program;
    private int semester;

    /** Needed by JPA. Not for application code. */
    protected Student() {
    }

    /**
     * Creates a student.
     *
     * @param fullName the full name
     * @param email the login email
     * @param passwordHash the already hashed password
     * @param studentId the university student id
     * @param program the degree program, for example Software Engineering
     * @param semester the current semester
     */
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

    /** @return the university student id */
    public String getStudentId() { return studentId; }

    /** @return the degree program */
    public String getProgram() { return program; }

    /** @return the current semester */
    public int getSemester() { return semester; }
}