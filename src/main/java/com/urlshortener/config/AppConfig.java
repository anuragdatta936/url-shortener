package com.urlshortener.config;

import com.urlshortener.controller.UrlController;
import com.urlshortener.service.*;

/**
 * Wires all components together.
 *
 * In Spring Boot, this would be an @Configuration class with @Bean methods.
 * Here it's plain Java so the project compiles and runs without any framework.
 *
 * To switch storage backends, change the storageService() method:
 *   - InMemoryStorageService  → zero dependencies, data lost on restart
 *   - RedisStorageService     → Redis required, ultra-fast reads
 *   - DbStorageService        → MySQL/PostgreSQL, full persistence
 */
public class AppConfig {

    /**
     * Active storage backend.
     * Change this one line to switch between in-memory, Redis, or DB.
     */
    public StorageService storageService() {
        // ── Option A: In-memory (default — no setup needed) ──
        return new InMemoryStorageService();

        // ── Option B: Redis + DB ──
        // return new RedisStorageService();

        // ── Option C: Direct DB (MySQL) ──
        // return new DbStorageService(
        //     "jdbc:mysql://localhost:3306/urlshortener",
        //     "root",
        //     "yourpassword"
        // );
    }

    public UrlService urlService() {
        return new UrlServiceImpl(storageService());
    }

    public UrlController urlController() {
        return new UrlController(urlService());
    }
}
