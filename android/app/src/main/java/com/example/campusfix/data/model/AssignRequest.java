package com.example.campusfix.data.model;

/** Body of POST /api/admin/tickets/{id}/assign. */
public class AssignRequest {
    private final long staffId;

    public AssignRequest(long staffId) {
        this.staffId = staffId;
    }
}