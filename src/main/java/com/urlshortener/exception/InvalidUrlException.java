package com.urlshortener.exception;

/**
 * Thrown when the input URL is null, blank, or structurally invalid.
 * Maps to HTTP 400 Bad Request in the REST layer.
 */
public class InvalidUrlException extends RuntimeException {
    public InvalidUrlException(String message) {
        super(message);
    }
}
