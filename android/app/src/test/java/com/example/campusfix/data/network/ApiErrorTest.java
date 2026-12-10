package com.example.campusfix.data.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Map;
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

    @Test
    public void fieldErrorsFrom_validationBody_returnsFieldAndMessage() {
        String body = "{\"status\":400,\"error\":\"VALIDATION_FAILED\","
                + "\"message\":\"This email is already registered\","
                + "\"fieldErrors\":{\"email\":\"This email is already registered\"}}";
        Map<String, String> errors = ApiError.fieldErrorsFrom(body);
        assertEquals(1, errors.size());
        assertEquals("This email is already registered", errors.get("email"));
    }

    @Test
    public void fieldErrorsFrom_null_returnsEmpty() {
        assertTrue(ApiError.fieldErrorsFrom(null).isEmpty());
    }

    @Test
    public void fieldErrorsFrom_notJson_returnsEmpty() {
        assertTrue(ApiError.fieldErrorsFrom("<html>502</html>").isEmpty());
    }

    @Test
    public void fieldErrorsFrom_noFieldErrors_returnsEmpty() {
        assertTrue(ApiError.fieldErrorsFrom("{\"status\":401,\"message\":\"x\"}").isEmpty());
    }
}