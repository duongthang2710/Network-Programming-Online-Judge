package vn.edu.ptit.npoj.domain.exam;

import java.time.Instant;
import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record ExamAccessTarget(
        UUID sessionId,
        int position,
        UUID questionVersionId,
        String questionAlias,
        String questionTitle,
        ProtocolType protocolType,
        Instant deadlineAt
) { }
