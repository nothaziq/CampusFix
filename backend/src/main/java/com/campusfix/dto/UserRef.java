package com.campusfix.dto;

/** A short reference to a person: enough to show a name. */
public record UserRef(Long id, String fullName) {
}