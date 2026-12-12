package com.example.campusfix.data.model;

/** One comment of a ticket, as in docs/api-contract.md. */
public class Comment {
    private long id;
    private String text;
    private String postedAt;
    private Author author;

    public long getId() { return id; }
    public String getText() { return text; }
    public String getPostedAt() { return postedAt; }
    public Author getAuthor() { return author; }

    public static class Author {
        private long id;
        private String fullName;
        private String role;

        public long getId() { return id; }
        public String getFullName() { return fullName; }
        public String getRole() { return role; }
    }
}