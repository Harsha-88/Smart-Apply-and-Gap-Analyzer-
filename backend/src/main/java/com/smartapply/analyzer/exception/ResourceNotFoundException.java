package com.smartapply.analyzer.exception;

/**
 * Thrown when the client asks for a resumeId / analysisId that doesn't
 * exist in the database (e.g. GET /api/export/pdf/9999 but there's no
 * analysis with id 9999).
 *
 * Caught centrally by {@link GlobalExceptionHandler} and turned into a
 * clean 404 response instead of a scary stack trace.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
