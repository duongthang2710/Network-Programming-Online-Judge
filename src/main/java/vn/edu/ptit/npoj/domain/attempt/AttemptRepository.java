package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface AttemptRepository {

    Attempt create(Attempt attempt);

    void appendEvent(UUID attemptId, String stage, String eventType, Instant occurredAt);

    Optional<Attempt> findByIdAndUserId(UUID attemptId, UUID userId);

    AttemptHistoryPage findHistoryByUserId(UUID userId, int page, int size);

    List<QuestionAttemptCommunication> findPracticeCommunications(
            UUID userId,
            String questionAlias,
            int limit
    );

    Set<String> findAcceptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    );

    Set<String> findAttemptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    );

    Optional<Attempt> claimByStudentCodeAndQCodeHash(
            String studentCode,
            String qCodeHash,
            Instant now
    );

    List<UUID> expireOverdue(Instant now);
}
