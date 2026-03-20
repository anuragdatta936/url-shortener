package com.urlshortener.service;

import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.UrlExpiredException;
import com.urlshortener.model.UrlMapping;
import com.urlshortener.util.Base62Encoder;

import java.net.URI;
import java.util.Optional;

/**
 * Core business logic for URL shortening.
 *
 * This class is intentionally stateless — all mutable state lives in StorageService.
 * That makes it safe to use as a singleton in Spring Boot (thread-safe by design).
 *
 * Design pattern used: Strategy — StorageService is injected, not hardcoded,
 * so the storage backend can be swapped without touching this class.
 */
public class UrlServiceImpl implements UrlService {

    private static final int DEFAULT_SHORT_CODE_MIN_LENGTH = 6;
    private final StorageService storage;

    /**
     * Constructor injection — preferred over field injection for testability.
     * In Spring Boot, annotate with @Service and @Autowired on the constructor.
     */
    public UrlServiceImpl(StorageService storage) {
        this.storage = storage;
    }

    // ── Public API ───────────────────────────────────────────────────────────

    @Override
    public String shorten(String longUrl) {
        validate(longUrl);
        return createMapping(longUrl, -1);
    }

    @Override
    public String shortenWithExpiry(String longUrl, int ttlDays) {
        validate(longUrl);
        if (ttlDays <= 0) {
            throw new IllegalArgumentException("TTL must be a positive number of days");
        }
        return createMapping(longUrl, ttlDays);
    }

    @Override
    public Optional<String> resolve(String shortCode) {
        Optional<UrlMapping> mapping = storage.findByCode(shortCode);

        if (!mapping.isPresent()) {
            return Optional.empty();
        }

        UrlMapping m = mapping.get();

        // Check expiry before redirecting
        if (m.isExpired()) {
            throw new UrlExpiredException("The link '" + shortCode + "' has expired.");
        }

        // Fire-and-forget analytics increment (in production: make this async)
        storage.incrementClickCount(shortCode);

        return Optional.of(m.getLongUrl());
    }

    @Override
    public Optional<UrlMapping> getDetails(String shortCode) {
        return storage.findByCode(shortCode);
    }

    @Override
    public boolean delete(String shortCode) {
        return storage.delete(shortCode);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Core creation flow:
     * 1. Ask storage for the next unique ID
     * 2. Encode it to Base62 — guaranteed unique if IDs are unique
     * 3. Build the UrlMapping and persist it
     * 4. Return just the short code (not the full URL — caller adds the domain)
     */
    private String createMapping(String longUrl, int ttlDays) {
        long id = storage.generateId();

        // Pad small IDs to ensure a minimum code length
        // e.g. ID=1 -> "1", but we want at least 6 chars for aesthetics + security
        long paddedId = ensureMinLength(id, DEFAULT_SHORT_CODE_MIN_LENGTH);
        String shortCode = Base62Encoder.encode(paddedId);

        UrlMapping mapping = (ttlDays > 0)
                ? UrlMapping.withTtl(id, shortCode, longUrl, ttlDays)
                : UrlMapping.permanent(id, shortCode, longUrl);

        storage.save(mapping);
        return shortCode;
    }

    /**
     * Pads an ID so its Base62 encoding is at least minLength characters.
     * 62^5 = ~916 million — any ID below that gets offset to guarantee 6 chars.
     */
    private long ensureMinLength(long id, int minLength) {
        long minId = 1;
        for (int i = 0; i < minLength - 1; i++) {
            minId *= 62;
        }
        return id < minId ? id + minId : id;
    }

    /**
     * Basic URL validation — rejects null, blank, or structurally invalid URLs.
     * In production, you'd also check against a blocklist of malicious domains.
     */
    private void validate(String url) {
        if (url == null || url.trim().isEmpty()) {
            throw new InvalidUrlException("URL must not be blank");
        }
        try {
            URI uri = new URI(url);
            if (!uri.isAbsolute()) {
                throw new InvalidUrlException("URL must be absolute (include http:// or https://)");
            }
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                throw new InvalidUrlException("URL scheme must be http or https, got: " + scheme);
            }
        } catch (java.net.URISyntaxException e) {
            throw new InvalidUrlException("Malformed URL: " + url);
        }
    }
}
