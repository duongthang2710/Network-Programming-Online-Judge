package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.UUID;

public record Attempt(
        UUID id,
        UUID userId,
        UUID questionVersionId,
        String runtimeQCodeHash,
        AttemptState state,
        Verdict verdict,
        long seed,
        Instant referenceTime,
        Instant startedAt,
        Instant deadlineAt,
        Instant finishedAt,
        int version
) {
}
