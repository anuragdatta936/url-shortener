package com.urlshortener.service;

import com.urlshortener.model.UrlMapping;

import java.util.Optional;

/**
 * Core contract for URL shortening operations.
 *
 * Programming to an interface lets you swap implementations freely —
 * e.g. swap InMemoryUrlService for a real DB-backed one in tests or prod.
 */
public interface UrlService {

    /**
     * Shortens a long URL and stores the mapping.
     *
     * @param longUrl  The original URL to shorten (must be a valid URL)
     * @return         The generated short code (e.g. "6LAze")
     */
    String shorten(String longUrl);

    /**
     * Shortens a long URL with a TTL (time-to-live).
     *
     * @param longUrl  The original URL to shorten
     * @param ttlDays  Number of days before the link expires
     * @return         The generated short code
     */
    String shortenWithExpiry(String longUrl, int ttlDays);

    /**
     * Resolves a short code back to the original long URL.
     * Also increments the click counter for analytics.
     *
     * @param shortCode  The 6-7 character short code
     * @return           The original long URL, or empty if not found / expired
     */
    Optional<String> resolve(String shortCode);

    /**
     * Returns the full mapping details for a short code.
     * Useful for admin or analytics endpoints.
     *
     * @param shortCode  The short code to look up
     * @return           The full UrlMapping, or empty if not found
     */
    Optional<UrlMapping> getDetails(String shortCode);

    /**
     * Deletes a short code mapping entirely.
     *
     * @param shortCode  The short code to delete
     * @return           true if it existed and was deleted, false otherwise
     */
    boolean delete(String shortCode);
}
