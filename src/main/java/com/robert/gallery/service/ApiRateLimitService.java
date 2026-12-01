package com.robert.gallery.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HexFormat;

@ApplicationScoped
public class ApiRateLimitService {

    private static final Logger LOG = Logger.getLogger(ApiRateLimitService.class);
    private static final String UPSERT_SQL = """
            INSERT INTO api_rate_limit_windows (bucket_key, hits, expires_at)
            VALUES (?, 1, ?)
            ON CONFLICT (bucket_key) DO UPDATE
            SET hits = api_rate_limit_windows.hits + 1
            RETURNING hits
            """;

    @Inject
    DataSource dataSource;

    @ConfigProperty(name = "app.rate-limit.auth.requests", defaultValue = "10")
    int authRequests;

    @ConfigProperty(name = "app.rate-limit.auth.window-seconds", defaultValue = "600")
    int authWindowSeconds;

    @ConfigProperty(name = "app.rate-limit.bid.requests", defaultValue = "30")
    int bidRequests;

    @ConfigProperty(name = "app.rate-limit.bid.window-seconds", defaultValue = "60")
    int bidWindowSeconds;

    @ConfigProperty(name = "app.rate-limit.checkout.requests", defaultValue = "5")
    int checkoutRequests;

    @ConfigProperty(name = "app.rate-limit.checkout.window-seconds", defaultValue = "60")
    int checkoutWindowSeconds;

    public RateLimitResult consume(String scope, String clientAddress, int maxRequests, int windowSeconds)
            throws SQLException {
        if (maxRequests < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("Rate limit configuration must be positive");
        }
        Instant now = Instant.now();
        long startEpoch = now.getEpochSecond() / windowSeconds * windowSeconds;
        Instant expiresAt = Instant.ofEpochSecond(startEpoch + windowSeconds);
        String bucketKey = digest(scope + "|" + clientAddress + "|" + startEpoch);
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(UPSERT_SQL)) {
            statement.setString(1, bucketKey);
            statement.setTimestamp(2, Timestamp.from(expiresAt));
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Rate limit counter upsert returned no row");
                }
                int hits = result.getInt(1);
                int retryAfter = Math.max(1, (int) (expiresAt.getEpochSecond() - now.getEpochSecond()));
                return new RateLimitResult(hits <= maxRequests, retryAfter, Math.max(0, maxRequests - hits));
            }
        }
    }

    public int authRequests() {
        return authRequests;
    }

    public int authWindowSeconds() {
        return authWindowSeconds;
    }

    public int bidRequests() {
        return bidRequests;
    }

    public int bidWindowSeconds() {
        return bidWindowSeconds;
    }

    public int checkoutRequests() {
        return checkoutRequests;
    }

    public int checkoutWindowSeconds() {
        return checkoutWindowSeconds;
    }

    @io.quarkus.scheduler.Scheduled(every = "1h")
    void removeExpiredWindows() {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("DELETE FROM api_rate_limit_windows WHERE expires_at < ?")) {
            statement.setTimestamp(1, Timestamp.from(Instant.now().minusSeconds(86_400)));
            statement.executeUpdate();
        } catch (SQLException exception) {
            LOG.error("Could not clean expired API rate limit counters", exception);
        }
    }

    private String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
