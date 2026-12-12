package com.example.campusfix.data.model;

/** Body of POST /api/tickets/{id}/confirm: a rating from 1 to 5. */
public class ConfirmRequest {
    private final int rating;

    public ConfirmRequest(int rating) {
        this.rating = rating;
    }
}