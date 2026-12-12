package com.example.campusfix.data.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import org.junit.Test;
import retrofit2.Response;

public class ApiResultsTest {

    private static final String FALLBACK = "Something went wrong";

    private static ResponseBody json(String text) {
        return ResponseBody.create(text, MediaType.parse("application/json"));
    }

    @Test
    public void loading_hasNoDataAndNoMessage() {
        ApiResult<String> result = ApiResult.loading();

        assertTrue(result.isLoading());
        assertNull(result.getData());
        assertNull(result.getMessage());
    }

    @Test
    public void fromResponse_successWithBody_returnsSuccessWithData() {
        ApiResult<String> result = ApiResults.fromResponse(Response.success("tickets"), FALLBACK);

        assertTrue(result.isSuccess());
        assertEquals("tickets", result.getData());
    }

    @Test
    public void fromResponse_errorWithBackendMessage_returnsThatMessage() {
        Response<String> response = Response.error(401,
                json("{\"status\":401,\"message\":\"Invalid email or password\"}"));

        ApiResult<String> result = ApiResults.fromResponse(response, FALLBACK);

        assertTrue(result.isError());
        assertEquals("Invalid email or password", result.getMessage());
    }

    @Test
    public void fromResponse_errorWithUnreadableBody_returnsFallback() {
        Response<String> response = Response.error(502, json("<html>Bad gateway</html>"));

        ApiResult<String> result = ApiResults.fromResponse(response, FALLBACK);

        assertTrue(result.isError());
        assertEquals(FALLBACK, result.getMessage());
    }

    @Test
    public void fromResponse_successWithEmptyBody_isAnError() {
        Response<String> response = Response.success(null);

        ApiResult<String> result = ApiResults.fromResponse(response, FALLBACK);

        assertTrue(result.isError());
        assertEquals(FALLBACK, result.getMessage());
    }

    @Test
    public void fromFailure_returnsErrorWithTheNetworkMessage() {
        ApiResult<String> result = ApiResults.fromFailure("Cannot reach the server");

        assertTrue(result.isError());
        assertEquals("Cannot reach the server", result.getMessage());
    }
}