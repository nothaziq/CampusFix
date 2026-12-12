package com.example.campusfix.data.model;

/** Body of POST /api/tickets/{id}/comments. */
public class CommentRequest {
    private final String text;

    public CommentRequest(String text) {
        this.text = text;
    }
}