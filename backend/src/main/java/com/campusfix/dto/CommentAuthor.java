package com.campusfix.dto;

/** Who wrote a comment: enough to show a name and a role badge. */
public record CommentAuthor(Long id, String fullName, String role) {
}