package vn.edu.ptit.npoj.domain.question;

import java.util.UUID;

public record QuestionSummary(
        UUID id,
        int code,
        String alias,
        String title,
        ProtocolType protocolType,
        String level,
        QuestionSupportStatus supportStatus
) {
}
