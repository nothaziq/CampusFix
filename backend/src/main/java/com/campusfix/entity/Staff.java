package com.campusfix.entity;

import jakarta.persistence.Entity;

/** Maintenance or IT staff member who resolves tickets. */
@Entity
public class Staff extends User {

    private String employeeId;
    private String specialization;
    private boolean available = true;

    protected Staff() {
    }

    public Staff(String fullName, String email, String passwordHash,
                 String employeeId, String specialization) {
        super(fullName, email, passwordHash);
        this.employeeId = employeeId;
        this.specialization = specialization;
    }

    @Override
    public Role getRole() {
        return Role.STAFF;
    }

    public String getEmployeeId() { return employeeId; }
    public String getSpecialization() { return specialization; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}