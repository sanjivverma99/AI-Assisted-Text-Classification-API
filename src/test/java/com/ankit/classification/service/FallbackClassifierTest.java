package com.ankit.classification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ankit.classification.service.FallbackClassifier;
import org.junit.jupiter.api.Test;

class FallbackClassifierTest {

    private final FallbackClassifier classifier = new FallbackClassifier();

    @Test
    void complaintExampleIsComplaint() {
        assertEquals("Complaint",
                classifier.classify("My order arrived damaged and nobody replied to my mail").category());
    }

    @Test
    void unhappyQuestionIsComplaintNotQuery() {
        // Tie-break rule: problem matters more than question form.
        assertEquals("Complaint",
                classifier.classify("Why has my refund not arrived yet?").category());
    }

    @Test
    void informationQuestionIsQuery() {
        assertEquals("Query",
                classifier.classify("What are your delivery charges for Kolkata?").category());
    }

    @Test
    void praiseIsFeedback() {
        assertEquals("Feedback",
                classifier.classify("The new app design looks clean and easy to use").category());
    }

    @Test
    void unrelatedTextIsOther() {
        var result = classifier.classify("Meeting moved to 4 PM tomorrow");
        assertEquals("Other", result.category());
        assertEquals(0.50, result.confidence());
    }
}
