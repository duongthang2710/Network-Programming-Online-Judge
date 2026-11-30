package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AttemptRepository {

    Attempt create(Attempt attempt);

    void appendEvent(UUID attemptId, String stage, String eventType, Instant occurredAt);

    Optional<Attempt> findByIdAndUserId(UUID attemptId, UUID userId);
}
