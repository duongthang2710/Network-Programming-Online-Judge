package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.UUID;

public record QuestionAttemptCommunication(
        UUID id,
        Verdict verdict,
        String input,
        String expected,
        String submitted,
        Instant startedAt,
        Instant finishedAt
) { }
