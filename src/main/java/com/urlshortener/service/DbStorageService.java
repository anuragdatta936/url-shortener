package com.urlshortener.service;

import com.urlshortener.model.UrlMapping;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * JDBC-based storage service — talks directly to MySQL or PostgreSQL.
 *
 * Schema (run this SQL before starting the app):
 * ─────────────────────────────────────────────
 * CREATE TABLE urls (
 *     id          BIGINT AUTO_INCREMENT PRIMARY KEY,
 *     short_code  VARCHAR(16)  NOT NULL UNIQUE,
 *     long_url    TEXT         NOT NULL,
 *     created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
 *     expires_at  DATETIME     NULL,
 *     click_count BIGINT       NOT NULL DEFAULT 0
 * );
 * CREATE INDEX idx_short_code ON urls(short_code);
 * ─────────────────────────────────────────────
 *
 * In a real Spring Boot app, replace raw JDBC with Spring Data JPA.
 * This version uses plain JDBC so you can understand what's happening underneath.
 */
public class DbStorageService implements StorageService {

    private final String jdbcUrl;
    private final String username;
    private final String password;

    // Fallback counter — real DB uses AUTO_INCREMENT, this is only for the interface contract
    private final AtomicLong idCounter = new AtomicLong(0L);

    public DbStorageService(String jdbcUrl, String username, String password) {
        this.jdbcUrl  = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    // ── StorageService implementation ─────────────────────────────────────────

    @Override
    public long generateId() {
        /*
         * In a real system: the DB auto_increment generates IDs.
         * After INSERT, retrieve via Statement.getGeneratedKeys().
         * See save() for how this works in practice.
         */
        return idCounter.incrementAndGet();
    }

    @Override
    public void save(UrlMapping mapping) {
        String sql = "INSERT INTO urls (short_code, long_url, created_at, expires_at, click_count) "
                   + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, mapping.getShortCode());
            stmt.setString(2, mapping.getLongUrl());
            stmt.setTimestamp(3, Timestamp.valueOf(mapping.getCreatedAt()));
            stmt.setTimestamp(4, mapping.getExpiresAt() != null
                    ? Timestamp.valueOf(mapping.getExpiresAt()) : null);
            stmt.setLong(5, mapping.getClickCount());
            stmt.executeUpdate();

            // Retrieve the DB-generated ID and update the mapping object
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    mapping.setId(keys.getLong(1));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save URL mapping: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<UrlMapping> findByCode(String shortCode) {
        String sql = "SELECT id, short_code, long_url, created_at, expires_at, click_count "
                   + "FROM urls WHERE short_code = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, shortCode);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to find URL mapping: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    @Override
    public void incrementClickCount(String shortCode) {
        String sql = "UPDATE urls SET click_count = click_count + 1 WHERE short_code = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, shortCode);
            stmt.executeUpdate();
            // Atomic SQL UPDATE — no race condition, no need for application-level locking

        } catch (SQLException e) {
            // Non-critical operation — log but don't propagate
            System.err.println("Warning: failed to increment click count: " + e.getMessage());
        }
    }

    @Override
    public boolean delete(String shortCode) {
        String sql = "DELETE FROM urls WHERE short_code = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, shortCode);
            int rows = stmt.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete URL mapping: " + e.getMessage(), e);
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Connection getConnection() throws SQLException {
        /*
         * In production: use a connection pool (HikariCP — Spring Boot default).
         * Direct DriverManager calls are fine for learning, but slow under load
         * because each call opens a new TCP connection to the DB.
         */
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    private UrlMapping mapRow(ResultSet rs) throws SQLException {
        UrlMapping m = new UrlMapping();
        m.setId(rs.getLong("id"));
        m.setShortCode(rs.getString("short_code"));
        m.setLongUrl(rs.getString("long_url"));
        m.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        Timestamp exp = rs.getTimestamp("expires_at");
        m.setExpiresAt(exp != null ? exp.toLocalDateTime() : null);
        m.setClickCount(rs.getLong("click_count"));
        return m;
    }
}
