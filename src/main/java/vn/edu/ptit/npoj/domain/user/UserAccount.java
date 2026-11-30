package vn.edu.ptit.npoj.domain.user;

import java.time.Instant;
import java.util.UUID;

public record UserAccount(
        UUID id,
        String studentCode,
        String passwordHash,
        String displayName,
        UserRole role,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}

