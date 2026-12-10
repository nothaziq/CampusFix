package com.example.campusfix.data.network;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ApiErrorTest {

    private static final String FALLBACK = "Something went wrong";

    @Test
    public void messageFrom_backendBody_returnsMessage() {
        String body = "{\"status\":401,\"error\":\"BAD_CREDENTIALS\","
                + "\"message\":\"Invalid email or password\"}";
        assertEquals("Invalid email or password", ApiError.messageFrom(body, FALLBACK));
    }

    @Test
    public void messageFrom_null_returnsFallback() {
        assertEquals(FALLBACK, ApiError.messageFrom(null, FALLBACK));
    }

    @Test
    public void messageFrom_notJson_returnsFallback() {
        assertEquals(FALLBACK, ApiError.messageFrom("<html>502</html>", FALLBACK));
    }

    @Test
    public void messageFrom_noMessageField_returnsFallback() {
        assertEquals(FALLBACK, ApiError.messageFrom("{\"status\":500}", FALLBACK));
    }

    @Test
    public void messageFrom_blankMessage_returnsFallback() {
        assertEquals(FALLBACK, ApiError.messageFrom("{\"message\":\"  \"}", FALLBACK));
    }
}