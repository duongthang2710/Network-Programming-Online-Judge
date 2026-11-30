package vn.edu.ptit.npoj.domain.question;

import java.util.UUID;

public record QuestionSource(
        UUID sourceId,
        int sourceCode,
        String alias,
        String title,
        String statementHtml,
        ProtocolType protocolType,
        String level,
        String sourceStatus,
        boolean publicQuestion,
        String manifestJson,
        String checksum
) {
}
