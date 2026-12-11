package com.suchakai.backend.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight Gemini Developer REST API client built on Spring RestClient.
 * Tries gemini-2.0-flash first and automatically falls back to gemini-1.5-flash on error.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    public static final String PRIMARY_MODEL = "gemini-2.0-flash";
    public static final String FALLBACK_MODEL = "gemini-1.5-flash";

    private final RestClient restClient;
    private final String apiKey;

    public GeminiClient(
            RestClient.Builder restClientBuilder,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String generateJsonContent(String prompt) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", prompt))
                )),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );
        return callWithFallback(body);
    }

    public String generateChat(String systemInstruction, List<ChatTurn> history, String userMessage) {
        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null) {
            for (ChatTurn turn : history) {
                contents.add(Map.of(
                        "role", turn.role(),
                        "parts", List.of(Map.of("text", turn.content()))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userMessage))
        ));

        Map<String, Object> body = new LinkedHashMap<>();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            body.put("systemInstruction", Map.of(
                    "parts", List.of(Map.of("text", systemInstruction))
            ));
        }
        body.put("contents", contents);
        body.put("generationConfig", Map.of(
                "temperature", 0.7,
                "maxOutputTokens", 500
        ));
        return callWithFallback(body);
    }

    private String callWithFallback(Map<String, Object> requestBody) {
        if (!isConfigured()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }
        try {
            return callModel(PRIMARY_MODEL, requestBody);
        } catch (RuntimeException primaryErr) {
            log.warn("Primary Gemini model {} failed, falling back to {}: {}",
                    PRIMARY_MODEL, FALLBACK_MODEL, primaryErr.getMessage());
            return callModel(FALLBACK_MODEL, requestBody);
        }
    }

    private String callModel(String model, Map<String, Object> requestBody) {
        GeminiResponse response = restClient.post()
                .uri("/v1beta/models/{model}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(GeminiResponse.class);

        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new IllegalStateException("No candidates returned from Gemini model " + model);
        }
        Candidate first = response.candidates().get(0);
        if (first.content() == null || first.content().parts() == null || first.content().parts().isEmpty()) {
            throw new IllegalStateException("No content parts returned from Gemini model " + model);
        }
        String text = first.content().parts().get(0).text();
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Blank text returned from Gemini model " + model);
        }
        return text;
    }

    public record ChatTurn(String role, String content) {
    }

    private record GeminiResponse(List<Candidate> candidates) {
    }

    private record Candidate(Content content) {
    }

    private record Content(List<Part> parts) {
    }

    private record Part(String text) {
    }
}
