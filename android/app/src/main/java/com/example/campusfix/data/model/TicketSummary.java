package com.example.campusfix.data.model;

/** One row of GET /api/tickets, as described in docs/api-contract.md. */
public class TicketSummary {

    private long id;
    private String displayId;
    private String title;
    private String status;
    private String category;
    private String priority;
    private Location location;
    private String createdAt;

    public TicketSummary(long id, String displayId, String title, String status,
                         String category, String priority, Location location,
                         String createdAt) {
        this.id = id;
        this.displayId = displayId;
        this.title = title;
        this.status = status;
        this.category = category;
        this.priority = priority;
        this.location = location;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getDisplayId() { return displayId; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public Location getLocation() { return location; }
    public String getCreatedAt() { return createdAt; }

    public static class Location {
        private String building;
        private String floor;
        private String room;

        public Location(String building, String floor, String room) {
            this.building = building;
            this.floor = floor;
            this.room = room;
        }

        public String getBuilding() { return building; }
        public String getFloor() { return floor; }
        public String getRoom() { return room; }
    }
}