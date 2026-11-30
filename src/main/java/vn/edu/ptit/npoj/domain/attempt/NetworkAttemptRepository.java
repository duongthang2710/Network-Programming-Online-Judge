package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;

public interface NetworkAttemptRepository {

    Optional<QuestionRuntimeDescriptor> findQuestion(UUID questionVersionId);

    boolean storeChallenge(
            UUID attemptId,
            int expectedVersion,
            String requestId,
            GeneratedChallenge challenge,
            Instant occurredAt
    );

    Optional<NetworkAttemptSnapshot> findAwaitingById(UUID attemptId);

    Optional<NetworkAttemptSnapshot> findAwaitingByRequestId(String requestId);

    boolean close(
            UUID attemptId,
            int expectedVersion,
            Verdict verdict,
            String errorCode,
            Instant finishedAt
    );
}
