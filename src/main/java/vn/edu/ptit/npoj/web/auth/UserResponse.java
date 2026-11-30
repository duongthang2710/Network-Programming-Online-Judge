package vn.edu.ptit.npoj.web.auth;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.security.JudgePrincipal;

public record UserResponse(
        UUID id,
        String studentCode,
        String displayName,
        UserRole role
) {
    static UserResponse from(UserAccount account) {
        return new UserResponse(account.id(), account.studentCode(), account.displayName(), account.role());
    }

    static UserResponse from(JudgePrincipal principal) {
        return new UserResponse(
                principal.userId(), principal.studentCode(), principal.displayName(), principal.role()
        );
    }
}
