package com.ankit.classification.service;

import com.ankit.classification.dto.ClassifyResponse;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Simple keyword classifier.
 * This is only a safety net: it answers when the AI key is missing,
 * the AI call fails, or the AI returns invalid output, so the API
 * never breaks during a demo. The AI model is the main path.
 */
@Service
public class FallbackClassifier {

    private static final List<String> COMPLAINT_WORDS = List.of(
            "damaged", "broken", "not working", "refund", "worst", "complaint",
            "issue", "problem", "delayed", "missing", "failed", "error",
            "unhappy", "poor", "late", "cancelled", "canceled", "wrong",
            "not received", "no response", "nobody replied");

    private static final List<String> QUERY_STARTERS = List.of(
            "how", "what", "when", "where", "why", "can", "do", "does", "is", "are");

    private static final List<String> QUERY_WORDS = List.of(
            "price", "charges", "timing", "available", "delivery charges");

    private static final List<String> FEEDBACK_WORDS = List.of(
            "great", "good", "excellent", "love", "liked", "amazing", "awesome",
            "suggestion", "feedback", "happy", "satisfied", "nice", "clean",
            "easy to use", "thank you", "thanks");

    /**
     * Order matters: complaint is checked first, so a message that is both
     * unhappy and asking a question ("Why has my refund not arrived?")
     * is classified as Complaint.
     */
    public ClassifyResponse classify(String rawText) {
        String text = rawText.toLowerCase().trim();

        if (containsAny(text, COMPLAINT_WORDS)) {
            return new ClassifyResponse("Complaint", 0.70);
        }

        String firstWord = text.split("\\s+")[0].replaceAll("[^a-z]", "");
        if (text.endsWith("?") || QUERY_STARTERS.contains(firstWord) || containsAny(text, QUERY_WORDS)) {
            return new ClassifyResponse("Query", 0.70);
        }

        if (containsAny(text, FEEDBACK_WORDS)) {
            return new ClassifyResponse("Feedback", 0.70);
        }

        return new ClassifyResponse("Other", 0.50);
    }

    private boolean containsAny(String text, List<String> words) {
        return words.stream().anyMatch(text::contains);
    }
}
