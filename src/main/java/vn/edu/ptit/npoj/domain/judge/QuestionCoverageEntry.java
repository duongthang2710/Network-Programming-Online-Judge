package vn.edu.ptit.npoj.domain.judge;

import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

public record QuestionCoverageEntry(
        String alias,
        ProtocolType protocolType,
        String implementationKey,
        QuestionSupportStatus status,
        String sourceChecksum,
        String decisionId
) {
}
