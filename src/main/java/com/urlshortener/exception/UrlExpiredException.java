package com.urlshortener.exception;

/**
 * Thrown when a short code exists but has passed its expiry date.
 * Maps to HTTP 410 Gone in the REST layer.
 */
public class UrlExpiredException extends RuntimeException {
    public UrlExpiredException(String message) {
        super(message);
    }
}
