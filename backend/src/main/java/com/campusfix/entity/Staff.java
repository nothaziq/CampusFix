package com.campusfix.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

/** Maintenance or IT staff member who resolves tickets. */
@Entity
public class Staff extends User {

    private String employeeId;
    private String specialization;
    private boolean available = true;

    @ManyToOne
    private Department department;

    /** Needed by JPA. Not for application code. */
    protected Staff() {
    }

    /**
     * Creates a staff member, available for work and not yet in a department.
     *
     * @param fullName the full name
     * @param email the login email
     * @param passwordHash the already hashed password
     * @param employeeId the staff member's employee number
     * @param specialization what the person is skilled in, for example plumbing
     */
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

    /** @return the employee number */
    public String getEmployeeId() { return employeeId; }

    /** @return what the staff member is skilled in */
    public String getSpecialization() { return specialization; }

    /** @return true if the staff member can take new tickets */
    public boolean isAvailable() { return available; }

    /** @param available true if the staff member can take new tickets */
    public void setAvailable(boolean available) { this.available = available; }

    /** @return the department the staff member belongs to, or null if none */
    public Department getDepartment() { return department; }

    /**
     * Records the department. Only {@link Department#addStaff(Staff)} calls this, so both
     * sides of the relation stay in step.
     *
     * @param department the department the staff member joins
     */
    void setDepartment(Department department) { this.department = department; }
}