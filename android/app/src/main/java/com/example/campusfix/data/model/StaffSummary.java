package com.example.campusfix.data.model;

/** One staff member of GET /api/admin/staff, as described in docs/api-contract.md. */
public class StaffSummary {
    private long id;
    private String fullName;
    private String email;
    private String employeeId;
    private String department;
    private boolean available;
    private boolean active;

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getEmployeeId() { return employeeId; }
    public String getDepartment() { return department; }
    public boolean isAvailable() { return available; }
    public boolean isActive() { return active; }
}