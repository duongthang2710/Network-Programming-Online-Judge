package vn.edu.ptit.npoj.domain.attempt;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record QuestionRuntimeDescriptor(
        UUID questionVersionId,
        String alias,
        ProtocolType protocolType
) {
}
