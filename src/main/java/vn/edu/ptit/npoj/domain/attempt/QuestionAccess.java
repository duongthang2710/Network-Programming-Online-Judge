package vn.edu.ptit.npoj.domain.attempt;

import java.time.Instant;
import java.util.UUID;

public record QuestionAccess(
        UUID id,
        UUID userId,
        UUID questionVersionId,
        String scopeType,
        String scopeKey,
        String qCode,
        String qCodeHash,
        Instant validUntil,
        Instant createdAt
) { }
