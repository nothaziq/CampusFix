package com.example.campusfix.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;

import com.example.campusfix.data.model.TicketSummary;

/** One ticket of the list, saved on the phone for one signed-in user. */
@Entity(tableName = "cached_tickets", primaryKeys = {"ownerId", "id"})
public class CachedTicket {

    public long ownerId;
    public long id;
    public String displayId;
    public String title;
    public String status;
    public String category;
    public String priority;
    public String building;
    public String floor;
    public String room;
    public String createdAt;

    /** Needed by Room. */
    public CachedTicket() {
    }

    /** Copies a ticket from the api so it can be saved for this user. */
    @NonNull
    public static CachedTicket from(long ownerId, @NonNull TicketSummary ticket) {
        CachedTicket row = new CachedTicket();
        row.ownerId = ownerId;
        row.id = ticket.getId();
        row.displayId = ticket.getDisplayId();
        row.title = ticket.getTitle();
        row.status = ticket.getStatus();
        row.category = ticket.getCategory();
        row.priority = ticket.getPriority();
        row.createdAt = ticket.getCreatedAt();
        TicketSummary.Location location = ticket.getLocation();
        if (location != null) {
            row.building = location.getBuilding();
            row.floor = location.getFloor();
            row.room = location.getRoom();
        }
        return row;
    }

    /** Turns the saved row back into the object the screen already knows. */
    @NonNull
    public TicketSummary toSummary() {
        TicketSummary.Location location = null;
        if (building != null || floor != null || room != null) {
            location = new TicketSummary.Location(building, floor, room);
        }
        return new TicketSummary(id, displayId, title, status, category, priority,
                location, createdAt);
    }
}