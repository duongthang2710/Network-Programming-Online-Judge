package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public interface NetworkAttemptRepository {

    Optional<QuestionRuntimeDescriptor> findQuestion(UUID questionVersionId);

    Optional<ReusableNetworkChallenge> findReusableChallenge(
            String studentCode,
            String qCodeHash,
            ProtocolType protocolType,
            Instant now
    );

    boolean storeChallenge(
            UUID attemptId,
            int expectedVersion,
            String requestId,
            GeneratedChallenge challenge,
            Instant occurredAt
    );

    Optional<NetworkAttemptSnapshot> findAwaitingById(UUID attemptId);

    Optional<NetworkAttemptSnapshot> findAwaitingByRequestId(String requestId);

    Optional<NetworkAttemptSnapshot> findAwaitingByCredentials(
            String studentCode,
            String qCodeHash,
            ProtocolType protocolType
    );

    Optional<NetworkAttemptSnapshot> findAwaitingByCorrelation(
            String studentCode, String qCodeHash, String requestId, ProtocolType protocolType
    );

    boolean close(
            UUID attemptId,
            int expectedVersion,
            Verdict verdict,
            String errorCode,
            Instant finishedAt
    );
}
