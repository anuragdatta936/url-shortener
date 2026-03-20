package com.urlshortener.model;

import java.time.LocalDateTime;

/**
 * POJO representing a URL mapping stored in the system.
 * Maps a short code to the original long URL with optional expiry.
 */
public class UrlMapping {

    private long id;
    private String shortCode;
    private String longUrl;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;   // null = never expires
    private long clickCount;

    public UrlMapping() {}

    public UrlMapping(long id, String shortCode, String longUrl,
                      LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.id         = id;
        this.shortCode  = shortCode;
        this.longUrl    = longUrl;
        this.createdAt  = createdAt;
        this.expiresAt  = expiresAt;
        this.clickCount = 0;
    }

    // ── Convenience factory ──────────────────────────────────────────────────

    /**
     * Creates a mapping that never expires.
     */
    public static UrlMapping permanent(long id, String shortCode, String longUrl) {
        return new UrlMapping(id, shortCode, longUrl, LocalDateTime.now(), null);
    }

    /**
     * Creates a mapping with a TTL in days.
     */
    public static UrlMapping withTtl(long id, String shortCode, String longUrl, int ttlDays) {
        return new UrlMapping(id, shortCode, longUrl,
                LocalDateTime.now(), LocalDateTime.now().plusDays(ttlDays));
    }

    // ── Business logic ───────────────────────────────────────────────────────

    /**
     * Returns true if this mapping has expired and should no longer redirect.
     */
    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    public void incrementClickCount() {
        this.clickCount++;
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public long getId()                       { return id; }
    public void setId(long id)                { this.id = id; }

    public String getShortCode()              { return shortCode; }
    public void setShortCode(String c)        { this.shortCode = c; }

    public String getLongUrl()                { return longUrl; }
    public void setLongUrl(String u)          { this.longUrl = u; }

    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }

    public LocalDateTime getExpiresAt()       { return expiresAt; }
    public void setExpiresAt(LocalDateTime t) { this.expiresAt = t; }

    public long getClickCount()               { return clickCount; }
    public void setClickCount(long c)         { this.clickCount = c; }

    @Override
    public String toString() {
        return "UrlMapping{id=" + id
                + ", shortCode='" + shortCode + '\''
                + ", longUrl='" + longUrl + '\''
                + ", expiresAt=" + expiresAt
                + ", clicks=" + clickCount + '}';
    }
}
