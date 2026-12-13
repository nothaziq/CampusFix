package com.example.campusfix.data.model;

/** Body of POST /api/devices/token. */
public class DeviceTokenRequest {
    private final String token;

    public DeviceTokenRequest(String token) {
        this.token = token;
    }
}
