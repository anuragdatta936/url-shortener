package com.urlshortener.service;

import com.urlshortener.model.UrlMapping;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Redis-backed storage service.
 *
 * In a real Spring Boot project, this would inject:
 *   - RedisTemplate<String, String> for key/value operations
 *   - A separate DbStorageService for persistent storage (Redis acts as cache layer)
 *
 * Architecture pattern used here: Cache-Aside
 *   READ:  check Redis first → on miss, fetch from DB → populate Redis → return
 *   WRITE: write to DB first (source of truth) → then cache in Redis
 *
 * This file shows the full pattern with placeholder Redis calls
 * that map 1:1 to real Jedis / Spring Data Redis methods.
 *
 * To use with Spring Boot, add to pom.xml:
 *   <dependency>
 *       <groupId>org.springframework.boot</groupId>
 *       <artifactId>spring-boot-starter-data-redis</artifactId>
 *   </dependency>
 */
public class RedisStorageService implements StorageService {

    // ── In a real app these would be @Autowired Spring beans ─────────────────
    // private final RedisTemplate<String, String> redis;
    // private final JdbcTemplate jdbc;  or  private final UrlMappingRepository repo;

    private static final String KEY_PREFIX     = "url:";   // Redis key: "url:abc123"
    private static final String COUNTER_KEY    = "url:id:counter";
    private static final int    CACHE_TTL_SECS = 3600;    // 1 hour cache TTL

    // Used here as a stand-in for Redis INCR — replace with redis.opsForValue().increment()
    private final AtomicLong idCounter = new AtomicLong(1_000_000L);

    // Stand-in for the DB layer — replace with actual JPA / JDBC calls
    private final InMemoryStorageService dbFallback = new InMemoryStorageService();

    // ── StorageService implementation ─────────────────────────────────────────

    @Override
    public long generateId() {
        /*
         * Real Redis call:
         *   return redis.opsForValue().increment(COUNTER_KEY);
         *
         * Redis INCR is atomic — even across multiple app servers,
         * every call returns a unique, monotonically increasing number.
         * This is the distributed-safe way to generate unique IDs.
         */
        return idCounter.incrementAndGet();
    }

    @Override
    public void save(UrlMapping mapping) {
        /*
         * Step 1 — Write to DB (source of truth)
         * Real call: repo.save(mapping);  or  jdbc.update("INSERT INTO urls ...", ...)
         */
        dbFallback.save(mapping);

        /*
         * Step 2 — Populate Redis cache (fast lookup path)
         * Real call:
         *   String key = KEY_PREFIX + mapping.getShortCode();
         *   redis.opsForValue().set(key, mapping.getLongUrl(), CACHE_TTL_SECS, TimeUnit.SECONDS);
         */
        System.out.println("[Redis] Cached: " + KEY_PREFIX + mapping.getShortCode()
                + " -> " + mapping.getLongUrl() + " (TTL: " + CACHE_TTL_SECS + "s)");
    }

    @Override
    public Optional<UrlMapping> findByCode(String shortCode) {
        String redisKey = KEY_PREFIX + shortCode;

        /*
         * Step 1 — Check Redis cache first (sub-millisecond)
         * Real call:
         *   String cached = redis.opsForValue().get(redisKey);
         *   if (cached != null) return Optional.of(buildFromCache(shortCode, cached));
         */
        System.out.println("[Redis] Cache lookup: " + redisKey);

        /*
         * Step 2 — Cache miss → fall back to DB
         * Real call:
         *   Optional<UrlMapping> fromDb = repo.findByShortCode(shortCode);
         */
        Optional<UrlMapping> fromDb = dbFallback.findByCode(shortCode);

        /*
         * Step 3 — Re-populate cache so next lookup is fast (cache warming)
         * Real call:
         *   fromDb.ifPresent(m ->
         *       redis.opsForValue().set(redisKey, m.getLongUrl(), CACHE_TTL_SECS, TimeUnit.SECONDS)
         *   );
         */
        fromDb.ifPresent(m ->
                System.out.println("[Redis] Cache miss — loaded from DB and re-cached: " + redisKey)
        );

        return fromDb;
    }

    @Override
    public void incrementClickCount(String shortCode) {
        /*
         * Increment in Redis atomically (no locking needed):
         *   redis.opsForValue().increment("clicks:" + shortCode);
         *
         * Periodically flush Redis click counts back to DB (e.g. every 5 minutes
         * via a scheduled job) rather than hitting the DB on every redirect.
         * This is a common pattern called "write-behind caching".
         */
        dbFallback.incrementClickCount(shortCode);
        System.out.println("[Redis] Incremented click counter for: " + shortCode);
    }

    @Override
    public boolean delete(String shortCode) {
        /*
         * Delete from both cache and DB:
         *   redis.delete(KEY_PREFIX + shortCode);
         *   redis.delete("clicks:" + shortCode);
         *   repo.deleteByShortCode(shortCode);
         */
        System.out.println("[Redis] Evicted from cache: " + KEY_PREFIX + shortCode);
        return dbFallback.delete(shortCode);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Reconstructs a minimal UrlMapping from a cached long URL.
     * In production, you might cache the full serialised object as JSON.
     */
    private UrlMapping buildFromCache(String shortCode, String longUrl) {
        return UrlMapping.permanent(0L, shortCode, longUrl);
    }
}
