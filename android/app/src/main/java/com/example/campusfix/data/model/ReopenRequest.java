package com.example.campusfix.data.model;

/** Body of POST /api/tickets/{id}/reopen: why the problem is not fixed. */
public class ReopenRequest {
    private final String reason;

    public ReopenRequest(String reason) {
        this.reason = reason;
    }
}