package com.example.campusfix.ui.auth;

import java.util.Locale;

/** Decides which home screen a user goes to after login. */
public final class RoleRouter {

    /** The home screens of the app. */
    public enum Destination { STUDENT, STAFF, ADMIN, UNKNOWN }

    private RoleRouter() {
    }

    /**
     * Maps the role text from the backend to a destination.
     *
     * @param role "STUDENT", "STAFF" or "ADMIN", any letter case, may be null
     * @return the matching destination, UNKNOWN for anything else
     */
    public static Destination destinationFor(String role) {
        if (role == null) {
            return Destination.UNKNOWN;
        }
        switch (role.trim().toUpperCase(Locale.ROOT)) {
            case "STUDENT":
                return Destination.STUDENT;
            case "STAFF":
                return Destination.STAFF;
            case "ADMIN":
                return Destination.ADMIN;
            default:
                return Destination.UNKNOWN;
        }
    }
}