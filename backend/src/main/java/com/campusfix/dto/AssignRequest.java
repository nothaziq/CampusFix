package com.campusfix.dto;

/**
 * Body of POST /api/admin/tickets/{id}/assign.
 *
 * @param staffId the staff member who will work on the ticket
 */
public record AssignRequest(Long staffId) {
}
