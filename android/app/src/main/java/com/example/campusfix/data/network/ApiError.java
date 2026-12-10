package com.example.campusfix.data.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.Map;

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

    /**
     * Pulls the per-field messages out of a 400 body, for example
     * {"fieldErrors":{"email":"This email is already registered"}}.
     *
     * @param json the raw error body, may be null or not JSON
     * @return field name to message; empty when there are none
     */
    public static Map<String, String> fieldErrorsFrom(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                return result;
            }
            JsonElement errors = root.getAsJsonObject().get("fieldErrors");
            if (errors == null || !errors.isJsonObject()) {
                return result;
            }
            for (Map.Entry<String, JsonElement> entry : errors.getAsJsonObject().entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    result.put(entry.getKey(), entry.getValue().getAsString());
                }
            }
        } catch (JsonParseException e) {
            return new HashMap<>();
        }
        return result;
    }
}