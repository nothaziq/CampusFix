package com.campusfix.dto;

/** A stored photo ready to be sent back: its MIME type and its bytes. */
public record AttachmentFile(String contentType, byte[] content) {
}