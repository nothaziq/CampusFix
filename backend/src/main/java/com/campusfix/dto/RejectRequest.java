package com.campusfix.dto;

/**
 * Body of POST /api/admin/tickets/{id}/reject.
 *
 * @param reason why the ticket is rejected; must not be blank
 */
public record RejectRequest(String reason) {
}
