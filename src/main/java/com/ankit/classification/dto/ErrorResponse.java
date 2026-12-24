package com.ankit.classification.dto;

/**
 * Error response body, used for every error so the format is consistent.
 * Example JSON: { "error": "Field 'text' is required" }
 */
public record ErrorResponse(String error) {
}
