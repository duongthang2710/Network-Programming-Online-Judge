package vn.edu.ptit.npoj.domain.attempt;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record ReusableNetworkChallenge(
        UUID attemptId,
        String requestId,
        String payload,
        ProtocolType protocolType
) {
}
