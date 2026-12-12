package com.example.campusfix.data.model;

/** The backend's answer to a new report. */
public class TicketCreated {

    private long id;
    private String displayId;
    private String status;

    /** @return the ticket's database id */
    public long getId() { return id; }

    /** @return the id shown to people, for example "CF-12" */
    public String getDisplayId() { return displayId; }

    /** @return the status of the new ticket, normally "REPORTED" */
    public String getStatus() { return status; }
}