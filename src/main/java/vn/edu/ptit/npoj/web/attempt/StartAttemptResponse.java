package vn.edu.ptit.npoj.web.attempt;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.application.attempt.StartAttemptResult;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;

public record StartAttemptResponse(
        UUID id,
        UUID questionVersionId,
        AttemptState state,
        String runtimeQCode,
        Instant startedAt,
        Instant deadlineAt
) {
    public static StartAttemptResponse from(StartAttemptResult result) {
        var attempt = result.attempt();
        return new StartAttemptResponse(
                attempt.id(),
                attempt.questionVersionId(),
                attempt.state(),
                result.runtimeQCode(),
                attempt.startedAt(),
                attempt.deadlineAt()
        );
    }
}
