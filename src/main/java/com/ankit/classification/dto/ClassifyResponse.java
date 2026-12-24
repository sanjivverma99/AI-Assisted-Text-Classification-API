package com.ankit.classification.dto;

/**
 * Response body for POST /api/classify.
 * Example JSON: { "category": "Complaint", "confidence": 0.92 }
 */
public record ClassifyResponse(String category, double confidence) {
}
