package com.ankit.classification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Talks to the AI provider.
 * Works with any OpenAI-compatible chat API (Groq by default, OpenAI
 * by changing environment variables). Uses Java's built-in HttpClient
 * (Java 11+), so no extra HTTP library is needed.
 */
@Service
public class AiService {

    private static final String SYSTEM_PROMPT = """
            You are a text classification service. Classify the user message into exactly one of these categories: Complaint, Query, Feedback, Other.

            Definitions:
            - Complaint: the user is unhappy; something is broken, wrong, delayed or missing.
            - Query: the user is asking for information.
            - Feedback: the user is sharing an opinion, praise or a suggestion, with no problem.
            - Other: none of the above fits.

            If the message is both unhappy and asking a question, choose Complaint.

            Reply with ONLY a JSON object, no extra text, in this exact shape:
            {"category": "Complaint", "confidence": 0.92}
            confidence is your certainty, a number between 0 and 1.""";

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final long timeoutMs;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    // @Value reads these from application.properties, which reads them
    // from environment variables or the local .env file.
    public AiService(
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${ai.model:openai/gpt-oss-120b}") String model,
            @Value("${ai.timeout-ms:10000}") long timeoutMs) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.model = model;
        this.timeoutMs = timeoutMs;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Sends the text to the AI model and returns the model's raw reply text.
     * Throws an exception if the key is missing, the request times out, or
     * the provider returns an error. The caller decides what to do on failure.
     */
    public String askAiToClassify(String text) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("AI_API_KEY is not set");
        }

        // Build the request JSON with Jackson so the user text is escaped safely.
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "temperature", 0,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", text)));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("AI provider returned HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new IllegalStateException("AI provider returned an empty reply");
        }
        return content.asText();
    }
}
