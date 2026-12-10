package com.example.campusfix.data.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/** Reads the error body the backend sends, for example {"status":401,"message":"..."}. */
public final class ApiError {

    private ApiError() {
    }

    /**
     * Pulls the "message" text out of an error body.
     *
     * @param json the raw error body, may be null or not JSON
     * @param fallback what to return when no usable message is found
     * @return the server's message, or the fallback
     */
    public static String messageFrom(String json, String fallback) {
        if (json == null || json.trim().isEmpty()) {
            return fallback;
        }
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                return fallback;
            }
            JsonElement message = root.getAsJsonObject().get("message");
            if (message == null || !message.isJsonPrimitive()) {
                return fallback;
            }
            String text = message.getAsString();
            return text.trim().isEmpty() ? fallback : text;
        } catch (JsonParseException e) {
            return fallback;
        }
    }
}