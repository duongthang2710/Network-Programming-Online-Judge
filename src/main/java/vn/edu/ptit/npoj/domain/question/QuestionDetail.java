package vn.edu.ptit.npoj.domain.question;

import java.util.UUID;

public record QuestionDetail(
        UUID id,
        UUID versionId,
        int version,
        int code,
        String alias,
        String title,
        String statementHtml,
        ProtocolType protocolType,
        String level,
        QuestionSupportStatus supportStatus
) {
}
