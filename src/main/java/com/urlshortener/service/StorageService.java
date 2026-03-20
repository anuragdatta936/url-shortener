package com.urlshortener.service;

import com.urlshortener.model.UrlMapping;

import java.util.Optional;

/**
 * Abstraction over the persistence layer.
 *
 * Implementations can be:
 *   - InMemoryStorageService  (for tests / local dev — no dependencies)
 *   - DbStorageService        (MySQL / PostgreSQL via JDBC or JPA)
 *   - RedisStorageService     (Redis as primary store for ultra-low latency)
 *
 * The service layer (UrlServiceImpl) never knows which backend is in use.
 */
public interface StorageService {

    /**
     * Generates the next unique numeric ID.
     * In a real system, this comes from the DB auto-increment or a distributed
     * ID generator (e.g. Twitter Snowflake).
     */
    long generateId();

    /**
     * Persists a new URL mapping.
     *
     * @param mapping  The fully constructed UrlMapping to store
     */
    void save(UrlMapping mapping);

    /**
     * Fetches a URL mapping by its short code.
     *
     * @param shortCode  The 6-7 character short code
     * @return           The mapping if found, or empty
     */
    Optional<UrlMapping> findByCode(String shortCode);

    /**
     * Updates the click count for an existing mapping.
     * Called on every successful redirect.
     *
     * @param shortCode  The short code whose counter should be incremented
     */
    void incrementClickCount(String shortCode);

    /**
     * Removes a mapping from storage.
     *
     * @param shortCode  The short code to delete
     * @return           true if it existed and was removed
     */
    boolean delete(String shortCode);
}
