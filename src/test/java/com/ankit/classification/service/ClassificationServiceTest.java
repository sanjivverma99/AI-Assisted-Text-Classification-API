package com.ankit.classification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Tests AI reply validation.
 * This test lives in the same package as the service so it can call
 * the package-private parseAiReply method directly.
 */
class ClassificationServiceTest {

    // parseAiReply does not use the two collaborators, so null is fine here.
    private final ClassificationService service = new ClassificationService(null, null);

    @Test
    void validAiJsonReplyIsAccepted() {
        var result = service.parseAiReply("{\"category\": \"Complaint\", \"confidence\": 0.92}");
        assertEquals("Complaint", result.category());
        assertEquals(0.92, result.confidence());
    }

    @Test
    void aiReplyWrappedInCodeFencesIsAccepted() {
        var result = service.parseAiReply("```json\n{\"category\": \"Query\", \"confidence\": 0.8}\n```");
        assertEquals("Query", result.category());
    }

    @Test
    void lowercaseCategoryIsNormalised() {
        var result = service.parseAiReply("{\"category\": \"feedback\", \"confidence\": 0.66}");
        assertEquals("Feedback", result.category());
    }

    @Test
    void missingConfidenceUsesOurOwnMapping() {
        var result = service.parseAiReply("{\"category\": \"Query\"}");
        assertEquals(0.75, result.confidence());
    }

    @Test
    void confidenceAboveOneIsClamped() {
        var result = service.parseAiReply("{\"category\": \"Complaint\", \"confidence\": 1.4}");
        assertEquals(1.0, result.confidence());
    }

    @Test
    void unknownCategoryIsRejectedSoCallerCanFallBack() {
        assertNull(service.parseAiReply("{\"category\": \"Spam\", \"confidence\": 0.9}"));
    }

    @Test
    void nonJsonReplyIsRejectedSoCallerCanFallBack() {
        assertNull(service.parseAiReply("This looks like a complaint to me."));
    }
}
