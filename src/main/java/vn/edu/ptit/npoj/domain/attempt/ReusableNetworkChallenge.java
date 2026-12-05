package vn.edu.ptit.npoj.domain.attempt;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record ReusableNetworkChallenge(
        UUID attemptId,
        String requestId,
        String payload,
        ProtocolType protocolType,
        String alias
) {
    public ReusableNetworkChallenge(
            UUID attemptId, String requestId, String payload, ProtocolType protocolType
    ) {
        this(attemptId, requestId, payload, protocolType, null);
    }
}
