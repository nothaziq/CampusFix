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

    protected Department() {
    }

    public Department(String name, String email) {
        this.name = name;
        this.email = email;
    }

    /** Adds a staff member and records this department on them. */
    public void addStaff(Staff member) {
        staff.add(member);
        member.setDepartment(this);
    }

    public Long getDepartmentId() { return departmentId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public List<Staff> getStaff() { return Collections.unmodifiableList(staff); }
}