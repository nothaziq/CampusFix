package com.campusfix.gateway;

import com.campusfix.exception.AIServiceException;

/** Sends one request to Gemini and returns the raw reply. Lets tests run without a network. */
@FunctionalInterface
public interface GeminiTransport {

    /**
     * @param requestJson the request body
     * @return the reply body
     * @throws AIServiceException if Gemini cannot be reached or answers with an error
     */
    String send(String requestJson);
}