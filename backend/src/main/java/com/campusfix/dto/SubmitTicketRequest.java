package com.campusfix.dto;

import com.campusfix.entity.Category;

/** The fields a student fills in to report an issue. */
public record SubmitTicketRequest(
        String title,
        String description,
        String building,
        String floor,
        String room,
        Category category) {
}