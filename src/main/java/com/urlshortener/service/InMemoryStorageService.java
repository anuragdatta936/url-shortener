package com.urlshortener.service;

import com.urlshortener.model.UrlMapping;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory storage backend — no external dependencies.
 *
 * Use this for:
 *   - Unit tests (fast, zero setup)
 *   - Local development / demos
 *   - Learning how the system works before wiring up a real DB
 *
 * Thread safety:
 *   ConcurrentHashMap handles concurrent reads/writes safely.
 *   AtomicLong ensures IDs are unique even under concurrent requests.
 *
 * Limitation: all data is lost on restart (no persistence).
 */
public class InMemoryStorageService implements StorageService {

    // Start at 1 million so encoded short codes are at least 4 chars
    private final AtomicLong idCounter = new AtomicLong(1_000_000L);

    // shortCode -> UrlMapping
    private final Map<String, UrlMapping> store = new ConcurrentHashMap<>();

    @Override
    public long generateId() {
        // AtomicLong.incrementAndGet() is thread-safe — no two threads get the same ID
        return idCounter.incrementAndGet();
    }

    @Override
    public void save(UrlMapping mapping) {
        if (mapping == null || mapping.getShortCode() == null) {
            throw new IllegalArgumentException("Mapping and short code must not be null");
        }
        store.put(mapping.getShortCode(), mapping);
    }

    @Override
    public Optional<UrlMapping> findByCode(String shortCode) {
        if (shortCode == null || shortCode.trim().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(shortCode));
    }

    @Override
    public void incrementClickCount(String shortCode) {
        UrlMapping mapping = store.get(shortCode);
        if (mapping != null) {
            // In a production system this would be an atomic DB update
            mapping.incrementClickCount();
        }
    }

    @Override
    public boolean delete(String shortCode) {
        return store.remove(shortCode) != null;
    }

    /**
     * Returns total number of stored mappings — useful for testing.
     */
    public int size() {
        return store.size();
    }
}
