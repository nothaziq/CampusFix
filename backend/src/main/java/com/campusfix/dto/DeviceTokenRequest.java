package com.campusfix.dto;

/** Body of POST /api/devices/token: the phone's Firebase push token. */
public record DeviceTokenRequest(String token) {
}
