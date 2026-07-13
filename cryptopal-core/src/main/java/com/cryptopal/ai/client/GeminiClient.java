package com.cryptopal.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Thin HTTP client around the Google Gemini "generateContent" REST API.
 *
 * The API key is injected exclusively from the GEMINI_API_KEY environment
 * variable (never hardcoded) and sent via the x-goog-api-key header so it
 * never appears in URLs or request logs.
 */
@Slf4j
@Component
public class GeminiClient {

    /** Hard timeout so a slow LLM can never block a server thread indefinitely. */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final WebClient webClient;
    private final String apiKey;
    private final String model;

    public GeminiClient(WebClient.Builder webClientBuilder,
                        @Value("${gemini.api-key}") String apiKey,
                        @Value("${gemini.model}") String model) {
        this.webClient = webClientBuilder
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    /**
     * Sends a single-turn prompt to Gemini and returns the generated text.
     *
     * @throws IllegalStateException if the API key is not configured
     * @throws RuntimeException      on timeout, rate limiting, or any API failure
     *                               (callers are expected to catch and fall back)
     */
    public String generateContent(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }

        // Minimal generateContent payload: one user turn with one text part.
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                )
        );

        JsonNode response = webClient.post()
                .uri("/v1beta/models/{model}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(REQUEST_TIMEOUT);

        return extractText(response);
    }

    /** Pulls the answer text out of candidates[0].content.parts[0].text. */
    private String extractText(JsonNode response) {
        if (response == null) {
            throw new RuntimeException("Empty response from Gemini API");
        }
        JsonNode textNode = response.path("candidates").path(0)
                .path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            log.warn("Unexpected Gemini response shape: {}", response);
            throw new RuntimeException("Gemini API returned no usable text");
        }
        return textNode.asText();
    }
}
