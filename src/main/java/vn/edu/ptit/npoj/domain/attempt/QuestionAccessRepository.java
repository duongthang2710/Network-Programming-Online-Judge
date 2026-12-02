package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface QuestionAccessRepository {
    Optional<QuestionAccess> find(UUID userId, UUID questionVersionId, String scopeKey);

    QuestionAccess create(QuestionAccess access);

    Optional<QuestionAccess> findValidByCredentials(
            String studentCode, String qCodeHash, Instant now);
}
