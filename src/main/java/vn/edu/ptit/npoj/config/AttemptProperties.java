package vn.edu.ptit.npoj.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.attempt")
public record AttemptProperties(Duration ttl, Duration expirationScanInterval) {

    public AttemptProperties {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("app.attempt.ttl must be positive");
        }
        if (expirationScanInterval == null
                || expirationScanInterval.isZero()
                || expirationScanInterval.isNegative()) {
            throw new IllegalArgumentException(
                    "app.attempt.expiration-scan-interval must be positive"
            );
        }
    }
}
