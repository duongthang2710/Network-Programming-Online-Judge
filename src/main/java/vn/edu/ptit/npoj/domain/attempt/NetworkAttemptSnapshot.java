package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record NetworkAttemptSnapshot(
        UUID attemptId,
        String alias,
        ProtocolType protocolType,
        String expectedAnswer,
        Instant deadlineAt,
        int version
) {
}
