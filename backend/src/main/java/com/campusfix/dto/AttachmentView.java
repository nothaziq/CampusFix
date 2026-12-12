package com.campusfix.dto;

/** One photo in the ticket detail; the app downloads it with GET /api/attachments/{id}. */
public record AttachmentView(Long id, String fileType, String kind) {
}