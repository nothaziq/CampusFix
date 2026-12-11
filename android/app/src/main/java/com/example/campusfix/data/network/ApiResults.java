package com.example.campusfix.data.network;

import java.io.IOException;

import retrofit2.Response;

/** Turns what Retrofit gives back into an ApiResult. */
public final class ApiResults {

    private ApiResults() {
    }

    /**
     * Converts a finished response. A 2xx response with a body is a success; anything else
     * is an error carrying the backend's own message when it sent one.
     *
     * @param response what the server answered
     * @param fallbackMessage shown when the server's message cannot be read
     * @return SUCCESS with the body, or ERROR with a message
     */
    public static <T> ApiResult<T> fromResponse(Response<T> response, String fallbackMessage) {
        if (response.isSuccessful() && response.body() != null) {
            return ApiResult.success(response.body());
        }
        String rawBody = null;
        if (response.errorBody() != null) {
            try {
                rawBody = response.errorBody().string();
            } catch (IOException e) {
                rawBody = null;
            }
        }
        return ApiResult.error(ApiError.messageFrom(rawBody, fallbackMessage));
    }

    /**
     * Converts a request that never got an answer, for example no network or no server.
     *
     * @param networkMessage the friendly text to show
     * @return ERROR with that message
     */
    public static <T> ApiResult<T> fromFailure(String networkMessage) {
        return ApiResult.error(networkMessage);
    }
}