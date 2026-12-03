package vn.edu.ptit.npoj.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int authPerMinute,
        int apiPerMinute,
        int judgePerMinute,
        Duration cleanupInterval
) {
    public RateLimitProperties {
        if (authPerMinute < 1 || apiPerMinute < 1 || judgePerMinute < 1) {
            throw new IllegalArgumentException("Rate limits must be positive");
        }
        if (cleanupInterval == null || cleanupInterval.isZero() || cleanupInterval.isNegative()) {
            throw new IllegalArgumentException("Rate-limit cleanup interval must be positive");
        }
    }
}
