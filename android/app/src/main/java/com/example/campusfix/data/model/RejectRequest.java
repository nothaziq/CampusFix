package com.example.campusfix.data.model;

/** Body of POST /api/admin/tickets/{id}/reject. */
public class RejectRequest {
    private final String reason;

    public RejectRequest(String reason) {
        this.reason = reason;
    }
}
