package vn.edu.ptit.npoj.domain.question;

import java.time.Instant;
import java.util.UUID;

public record AdminQuestionVersion(
        UUID questionId,
        UUID versionId,
        int version,
        String alias,
        String title,
        ProtocolType protocolType,
        String level,
        String statementHtml,
        QuestionSupportStatus supportStatus,
        Instant publishedAt,
        Instant createdAt,
        boolean current
) { }
