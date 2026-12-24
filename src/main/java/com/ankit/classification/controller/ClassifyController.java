package com.ankit.classification.controller;

import com.ankit.classification.dto.ClassifyRequest;
import com.ankit.classification.dto.ClassifyResponse;
import com.ankit.classification.dto.ErrorResponse;
import com.ankit.classification.service.ClassificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for the classification endpoint.
 * Its only jobs: validate the input, call the service, send the response.
 * All classification logic lives in the service layer.
 */
@RestController
@RequestMapping("/api")
public class ClassifyController {

    private static final int MAX_TEXT_LENGTH = 2000;

    private final ClassificationService classificationService;

    // Constructor injection: Spring passes the service bean automatically.
    public ClassifyController(ClassificationService classificationService) {
        this.classificationService = classificationService;
    }

    @PostMapping("/classify")
    public ResponseEntity<?> classify(@RequestBody(required = false) ClassifyRequest request) {
        if (request == null || request.text() == null || request.text().isBlank()) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Field 'text' is required and must be a non-empty string"));
        }

        if (request.text().length() > MAX_TEXT_LENGTH) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse("Field 'text' must be at most " + MAX_TEXT_LENGTH + " characters"));
        }

        ClassifyResponse result = classificationService.classify(request.text().trim());
        return ResponseEntity.ok(result);
    }
}
