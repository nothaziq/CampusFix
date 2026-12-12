package com.campusfix.gateway;

import com.campusfix.exception.AIServiceException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Calls the Gemini REST API over HTTPS. The API key is sent in a header and never logged. */
public class HttpGeminiTransport implements GeminiTransport {

    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(7);
    private static final int HTTP_OK = 200;
    private static final int ERROR_BODY_LENGTH = 300;

    private final HttpClient client = HttpClient.newHttpClient();
    private final String apiKey;
    private final String model;

    /**
     * @param apiKey the Gemini API key; must not be blank
     * @param model the model name, for example gemini-flash-latest; must not be blank
     * @throws IllegalArgumentException if the key or the model is blank
     */
    public HttpGeminiTransport(String apiKey, String model) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be blank");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("model must not be blank");
        }
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String send(String requestJson) {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(BASE_URL + model + ":generateContent"))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                .build();
        try {
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != HTTP_OK) {
                String body = response.body();
                String shortBody = body.length() <= ERROR_BODY_LENGTH
                        ? body : body.substring(0, ERROR_BODY_LENGTH);
                throw new AIServiceException(
                        "Gemini answered HTTP " + response.statusCode() + ": " + shortBody);
            }
            return response.body();
        } catch (IOException e) {
            throw new AIServiceException("Gemini could not be reached" + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AIServiceException("Gemini call was interrupted", e);
        }
    }
}