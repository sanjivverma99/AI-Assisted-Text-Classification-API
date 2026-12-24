package com.ankit.classification.dto;

/**
 * Request body for POST /api/classify.
 * Example JSON: { "text": "My order arrived damaged" }
 *
 * A Java record is a short way to write an immutable data class.
 * Jackson (included with Spring Web) converts JSON to this object.
 */
public record ClassifyRequest(String text) {
}
