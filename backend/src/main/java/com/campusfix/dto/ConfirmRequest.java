package com.campusfix.dto;

/** Body of POST /api/tickets/{id}/confirm. */
public record ConfirmRequest(Integer rating) {
}