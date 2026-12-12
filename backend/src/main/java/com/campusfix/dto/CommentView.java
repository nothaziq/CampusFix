package com.campusfix.dto;
/** One comment as the API returns it. The date is ISO-8601 UTC text. */
public record CommentView(Long id, String text, String postedAt, CommentAuthor author) {
}