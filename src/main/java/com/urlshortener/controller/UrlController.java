package com.urlshortener.controller;

import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.UrlExpiredException;
import com.urlshortener.model.UrlMapping;
import com.urlshortener.service.UrlService;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * REST API controller for the URL shortener.
 *
 * In a real Spring Boot app, annotate the class with:
 *   @RestController
 *   @RequestMapping("/api")
 *
 * And annotate methods with @PostMapping, @GetMapping, etc.
 *
 * Endpoints:
 *   POST   /api/shorten              — shorten a URL
 *   POST   /api/shorten?ttlDays=7    — shorten with expiry
 *   GET    /{shortCode}              — redirect to original URL
 *   GET    /api/info/{shortCode}     — get full mapping details
 *   DELETE /api/{shortCode}          — delete a mapping
 *
 * This file uses plain Java Maps as request/response DTOs so it compiles
 * without Spring on the classpath. In a real project, create separate
 * ShortenRequest.java and ShortenResponse.java DTO classes.
 */
public class UrlController {

    private static final String BASE_URL = "https://short.ly/";  // configure in application.properties

    private final UrlService urlService;

    public UrlController(UrlService urlService) {
        this.urlService = urlService;
    }

    // ── POST /api/shorten ────────────────────────────────────────────────────

    /**
     * Shortens a long URL.
     *
     * Request body  : { "longUrl": "https://example.com/very/long/path" }
     * Request param : ?ttlDays=7  (optional — omit for permanent links)
     *
     * Response 200  : { "shortUrl": "https://short.ly/ab3Xyz", "shortCode": "ab3Xyz" }
     * Response 400  : { "error": "URL must not be blank" }
     *
     * Spring Boot annotation:
     *   @PostMapping("/shorten")
     *   public ResponseEntity<Map<String, String>> shorten(
     *       @RequestBody Map<String, String> body,
     *       @RequestParam(required = false) Integer ttlDays)
     */
    public Map<String, Object> shorten(String longUrl, Integer ttlDays) {
        try {
            String shortCode = (ttlDays != null)
                    ? urlService.shortenWithExpiry(longUrl, ttlDays)
                    : urlService.shorten(longUrl);

            Map<String, Object> response = new HashMap<>();
            response.put("shortCode", shortCode);
            response.put("shortUrl", BASE_URL + shortCode);
            response.put("status", 200);
            return response;

        } catch (InvalidUrlException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // ── GET /{shortCode} — redirect ──────────────────────────────────────────

    /**
     * Resolves a short code and returns the redirect target.
     *
     * Response 302  : Location: https://original-url.com
     * Response 404  : { "error": "Short code not found" }
     * Response 410  : { "error": "This link has expired" }
     *
     * Spring Boot annotation:
     *   @GetMapping("/{shortCode}")
     *   public ResponseEntity<Void> redirect(@PathVariable String shortCode)
     *   {
     *       Optional<String> longUrl = urlService.resolve(shortCode);
     *       return longUrl.map(url -> ResponseEntity
     *               .status(HttpStatus.FOUND)
     *               .header("Location", url)
     *               .build())
     *           .orElse(ResponseEntity.notFound().build());
     *   }
     */
    public Map<String, Object> redirect(String shortCode) {
        try {
            Optional<String> longUrl = urlService.resolve(shortCode);
            if (!longUrl.isPresent()) {
                return errorResponse(404, "Short code '" + shortCode + "' not found");
            }
            Map<String, Object> response = new HashMap<>();
            response.put("status", 302);
            response.put("location", longUrl.get());
            return response;

        } catch (UrlExpiredException e) {
            return errorResponse(410, e.getMessage());
        }
    }

    // ── GET /api/info/{shortCode} ─────────────────────────────────────────────

    /**
     * Returns full details about a short code — useful for analytics dashboards.
     *
     * Response 200  : { "shortCode": "ab3Xyz", "longUrl": "...", "clicks": 42, "expiresAt": "..." }
     * Response 404  : { "error": "Short code not found" }
     *
     * Spring Boot annotation:
     *   @GetMapping("/info/{shortCode}")
     *   public ResponseEntity<Map<String, Object>> info(@PathVariable String shortCode)
     */
    public Map<String, Object> getInfo(String shortCode) {
        Optional<UrlMapping> mapping = urlService.getDetails(shortCode);
        if (!mapping.isPresent()) {
            return errorResponse(404, "Short code '" + shortCode + "' not found");
        }
        UrlMapping m = mapping.get();
        Map<String, Object> response = new HashMap<>();
        response.put("status", 200);
        response.put("shortCode", m.getShortCode());
        response.put("longUrl", m.getLongUrl());
        response.put("shortUrl", BASE_URL + m.getShortCode());
        response.put("clicks", m.getClickCount());
        response.put("createdAt", m.getCreatedAt() != null ? m.getCreatedAt().toString() : null);
        response.put("expiresAt", m.getExpiresAt() != null ? m.getExpiresAt().toString() : "never");
        response.put("expired", m.isExpired());
        return response;
    }

    // ── DELETE /api/{shortCode} ───────────────────────────────────────────────

    /**
     * Deletes a URL mapping.
     *
     * Response 200  : { "message": "Deleted successfully" }
     * Response 404  : { "error": "Short code not found" }
     *
     * Spring Boot annotation:
     *   @DeleteMapping("/{shortCode}")
     *   public ResponseEntity<Map<String, String>> delete(@PathVariable String shortCode)
     */
    public Map<String, Object> delete(String shortCode) {
        boolean deleted = urlService.delete(shortCode);
        if (!deleted) {
            return errorResponse(404, "Short code '" + shortCode + "' not found");
        }
        Map<String, Object> response = new HashMap<>();
        response.put("status", 200);
        response.put("message", "Short code '" + shortCode + "' deleted successfully");
        return response;
    }

    // ── Private helper ────────────────────────────────────────────────────────

    private Map<String, Object> errorResponse(int statusCode, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("status", statusCode);
        error.put("error", message);
        return error;
    }
}
