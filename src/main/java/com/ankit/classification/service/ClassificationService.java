package com.ankit.classification.service;

import com.ankit.classification.dto.ClassifyResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Decides how a text gets classified:
 * 1. Try the AI model first (the main path).
 * 2. Validate whatever the AI returns before trusting it.
 * 3. If anything goes wrong, answer with the keyword fallback
 *    instead of failing the request.
 */
@Service
public class ClassificationService {

    private static final Logger log = LoggerFactory.getLogger(ClassificationService.class);

    static final List<String> ALLOWED_CATEGORIES = List.of("Complaint", "Query", "Feedback", "Other");

    // Our own confidence mapping, used only when the AI returns a valid
    // category but no usable confidence (the assignment allows this).
    private static final Map<String, Double> DEFAULT_CONFIDENCE = Map.of(
            "Complaint", 0.75,
            "Query", 0.75,
            "Feedback", 0.75,
            "Other", 0.55);

    private final AiService aiService;
    private final FallbackClassifier fallbackClassifier;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ClassificationService(AiService aiService, FallbackClassifier fallbackClassifier) {
        this.aiService = aiService;
        this.fallbackClassifier = fallbackClassifier;
    }

    public ClassifyResponse classify(String text) {
        if (aiService.isConfigured()) {
            try {
                String reply = aiService.askAiToClassify(text);
                ClassifyResponse result = parseAiReply(reply);
                if (result != null) {
                    log.info("[classify] source=ai category={} confidence={}",
                            result.category(), result.confidence());
                    return result;
                }
                log.warn("[classify] AI reply was invalid, using keyword fallback");
            } catch (Exception e) {
                log.warn("[classify] AI call failed ({}), using keyword fallback", e.getMessage());
            }
        } else {
            log.warn("[classify] AI_API_KEY not set, using keyword fallback");
        }

        ClassifyResponse fallback = fallbackClassifier.classify(text);
        log.info("[classify] source=fallback category={} confidence={}",
                fallback.category(), fallback.confidence());
        return fallback;
    }

    /**
     * Turns the AI's raw reply into a safe ClassifyResponse.
     * Returns null if the reply cannot be trusted, so the caller can fall back.
     */
    ClassifyResponse parseAiReply(String reply) {
        if (reply == null) {
            return null;
        }

        // Models sometimes wrap JSON in code fences like ```json ... ```
        String cleaned = reply.replace("```json", "").replace("```", "").trim();

        JsonNode node;
        try {
            node = objectMapper.readTree(cleaned);
        } catch (Exception e) {
            return null;
        }

        String rawCategory = node.path("category").asText("").trim();
        String category = ALLOWED_CATEGORIES.stream()
                .filter(allowed -> allowed.equalsIgnoreCase(rawCategory))
                .findFirst()
                .orElse(null);
        if (category == null) {
            return null;
        }

        JsonNode confidenceNode = node.path("confidence");
        double confidence;
        if (confidenceNode.isNumber()) {
            double value = Math.min(1.0, Math.max(0.0, confidenceNode.asDouble()));
            confidence = Math.round(value * 100.0) / 100.0;
        } else {
            confidence = DEFAULT_CONFIDENCE.get(category);
        }

        return new ClassifyResponse(category, confidence);
    }
}
