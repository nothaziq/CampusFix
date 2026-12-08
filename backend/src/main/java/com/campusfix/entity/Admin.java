package com.campusfix.entity;

import jakarta.persistence.Entity;

/** Administrator who reviews tickets and manages users. */
@Entity
public class Admin extends User {

    private int adminLevel;

    protected Admin() {
    }

    public Admin(String fullName, String email, String passwordHash, int adminLevel) {
        super(fullName, email, passwordHash);
        this.adminLevel = adminLevel;
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    public int getAdminLevel() { return adminLevel; }
}