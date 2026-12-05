package vn.edu.ptit.npoj.application.network;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record NetworkChallenge(
        UUID attemptId,
        String requestId,
        String payload,
        ProtocolType protocolType,
        String alias
) {
    public NetworkChallenge(
            UUID attemptId, String requestId, String payload, ProtocolType protocolType
    ) {
        this(attemptId, requestId, payload, protocolType, null);
    }
}
