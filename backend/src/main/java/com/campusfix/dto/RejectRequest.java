package com.campusfix.dto;

/** Body of POST /api/admin/tickets/{id}/reject. */
public record RejectRequest(String reason) {
}
