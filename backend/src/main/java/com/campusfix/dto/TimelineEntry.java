package com.campusfix.dto;

/** One point on the ticket's status timeline. */
public record TimelineEntry(String status, String changedAt) {
}