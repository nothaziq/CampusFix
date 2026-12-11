package com.campusfix.dto;

/** Body of POST /api/admin/tickets/{id}/assign. */
public record AssignRequest(Long staffId) {
}
