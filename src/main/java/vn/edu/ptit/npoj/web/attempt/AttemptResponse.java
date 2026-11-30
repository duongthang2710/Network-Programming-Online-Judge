package vn.edu.ptit.npoj.web.attempt;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.Verdict;

public record AttemptResponse(
        UUID id,
        UUID questionVersionId,
        AttemptState state,
        Verdict verdict,
        Instant startedAt,
        Instant deadlineAt,
        Instant finishedAt
) {
    static AttemptResponse from(Attempt attempt) {
        return new AttemptResponse(
                attempt.id(),
                attempt.questionVersionId(),
                attempt.state(),
                attempt.verdict(),
                attempt.startedAt(),
                attempt.deadlineAt(),
                attempt.finishedAt()
        );
    }
}
