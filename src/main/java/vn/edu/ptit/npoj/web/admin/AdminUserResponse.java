package vn.edu.ptit.npoj.web.admin;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserStatus;

public record AdminUserResponse(
        UUID id,
        String studentCode,
        String displayName,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    static AdminUserResponse from(UserAccount account) {
        return new AdminUserResponse(
                account.id(),
                account.studentCode(),
                account.displayName(),
                account.status(),
                account.createdAt(),
                account.updatedAt()
        );
    }
}
