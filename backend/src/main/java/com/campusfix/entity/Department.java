package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Campus unit that owns a group of staff, for example Electrical or IT. */
@Entity
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long departmentId;

    @Column(nullable = false, unique = true)
    private String name;

    private String email;

    @OneToMany(mappedBy = "department")
    private List<Staff> staff = new ArrayList<>();

    /** Needed by JPA. Not for application code. */
    protected Department() {
    }

    /**
     * Creates a department with no staff.
     *
     * @param name the department name, unique across departments
     * @param email the contact email of the department
     */
    public Department(String name, String email) {
        this.name = name;
        this.email = email;
    }

    /**
     * Adds a staff member and records this department on them.
     *
     * @param member the staff member who joins the department
     */
    public void addStaff(Staff member) {
        staff.add(member);
        member.setDepartment(this);
    }

    /** @return the database id, or null until the department has been saved */
    public Long getDepartmentId() { return departmentId; }

    /** @return the department name */
    public String getName() { return name; }

    /** @return the contact email */
    public String getEmail() { return email; }

    /** @return the staff of this department as a read-only list */
    public List<Staff> getStaff() { return Collections.unmodifiableList(staff); }
}