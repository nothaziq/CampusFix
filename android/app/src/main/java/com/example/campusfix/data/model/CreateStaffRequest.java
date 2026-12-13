package com.example.campusfix.data.model;

/** Body of POST /api/admin/users, as described in docs/api-contract.md. */
public class CreateStaffRequest {

    private final String fullName;
    private final String email;
    private final String password;
    private final String employeeId;
    private final String specialization;
    private final String department;

    /**
     * @param fullName the staff member's name
     * @param email the login email
     * @param password at least 8 characters, checked by the backend
     * @param employeeId the staff number, for example E-31
     * @param specialization what the person does, for example Plumbing
     * @param department one of Electrical, Plumbing, IT, HVAC, Furniture, Cleaning
     */
    public CreateStaffRequest(String fullName, String email, String password,
                              String employeeId, String specialization, String department) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.employeeId = employeeId;
        this.specialization = specialization;
        this.department = department;
    }
}