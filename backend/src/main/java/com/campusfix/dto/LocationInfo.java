package com.campusfix.dto;

/** Where the issue is, as the app receives it. */
public record LocationInfo(String building, String floor, String room) {
}