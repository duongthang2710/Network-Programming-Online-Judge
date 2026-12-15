package vn.edu.ptit.npoj.domain.login;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LoginSessionModels {
    private LoginSessionModels() { }
    public record Page<T>(List<T> content, int page, int size, long totalElements, long recentWindowSeconds) {
        public Page { content = List.copyOf(content); }
    }
    public record Account(UUID userId, String studentCode, String displayName, String role, String accountStatus,
            long activeSessions, long recentSessions, long activeBrowsers, long recentBrowsers,
            long unknownBrowsers, long distinctIps, Instant lastLoginAt, Instant lastSeenAt) { }
    public record SessionView(UUID id, String browserReference, String clientLabel, String userAgent,
            String firstIp, String lastIp, Instant loginAt, Instant observedAt, Instant lastSeenAt,
            Instant expiresAt, String state, boolean metadataKnown, boolean current,
            Instant endedAt, String endReason) { }
    public record AccountDetail(Account account, Page<SessionView> sessions) { }
    /** Internal only: never return the authentication session ID from a controller. */
    public record Stored(UUID id, UUID userId, String sessionId, UUID deviceId, long loginAt,
            long observedAt, long lastSeenAt, long expiresAt, String firstIp, String lastIp,
            String userAgent, String clientLabel, boolean metadataKnown, Long endedAt) { }
}
