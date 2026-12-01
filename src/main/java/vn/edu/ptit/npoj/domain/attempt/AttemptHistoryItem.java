package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record AttemptHistoryItem(
        UUID id,
        String questionAlias,
        String questionTitle,
        ProtocolType protocolType,
        AttemptState state,
        Verdict verdict,
        Instant startedAt,
        Instant deadlineAt,
        Instant finishedAt
) { }
