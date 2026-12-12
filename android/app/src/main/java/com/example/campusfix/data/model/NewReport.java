package com.example.campusfix.data.model;

import java.io.File;

/** Everything a student sends when reporting an issue. */
public class NewReport {

    public final String title;
    public final String description;
    public final String building;
    public final String floor;
    public final String room;
    /** A backend category name, for example "PLUMBING". */
    public final String category;
    /** A JPEG to upload, or null when there is no photo. */
    public final File photo;

    public NewReport(String title, String description, String building, String floor,
                     String room, String category, File photo) {
        this.title = title;
        this.description = description;
        this.building = building;
        this.floor = floor;
        this.room = room;
        this.category = category;
        this.photo = photo;
    }
}