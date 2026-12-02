package vn.edu.ptit.npoj.domain.user;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository {

    Optional<UserAccount> findById(UUID id);

    Optional<UserAccount> findByStudentCode(String studentCode);

    List<UserAccount> findStudents(UserStatus status);

    UserAccount create(UserAccount account);

    Optional<UserAccount> updateStudentStatus(
            UUID id,
            UserStatus expectedStatus,
            UserStatus newStatus,
            Instant updatedAt
    );

    void recordStatusReview(
            UUID targetUserId,
            UUID reviewerUserId,
            UserStatus previousStatus,
            UserStatus newStatus,
            Instant reviewedAt
    );
}

