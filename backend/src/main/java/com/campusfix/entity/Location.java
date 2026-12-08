package com.campusfix.entity;

import jakarta.persistence.Embeddable;

/** Where on campus an issue is. Stored inside the ticket's own table. */
@Embeddable
public class Location {

    private String building;
    private String floor;
    private String room;

    protected Location() {
    }

    public Location(String building, String floor, String room) {
        this.building = building;
        this.floor = floor;
        this.room = room;
    }

    public String getBuilding() { return building; }
    public String getFloor() { return floor; }
    public String getRoom() { return room; }
}