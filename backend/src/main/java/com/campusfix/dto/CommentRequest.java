package com.campusfix.dto;

/**
 * Body of POST /api/tickets/{id}/comments.
 *
 * @param text the comment; must not be blank
 */
public record CommentRequest(String text) {
}
