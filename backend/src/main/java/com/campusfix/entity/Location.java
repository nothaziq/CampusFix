package com.campusfix.entity;

import jakarta.persistence.Embeddable;

/** Where on campus an issue is. Stored inside the ticket's own table. */
@Embeddable
public class Location {

    private String building;
    private String floor;
    private String room;

    /** Needed by JPA. Not for application code. */
    protected Location() {
    }

    /**
     * Creates a location.
     *
     * @param building the building name
     * @param floor the floor, may be null
     * @param room the room, may be null
     */
    public Location(String building, String floor, String room) {
        this.building = building;
        this.floor = floor;
        this.room = room;
    }

    /** @return the building name */
    public String getBuilding() { return building; }

    /** @return the floor, or null if not given */
    public String getFloor() { return floor; }

    /** @return the room, or null if not given */
    public String getRoom() { return room; }
}