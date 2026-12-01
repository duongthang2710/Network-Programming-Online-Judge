package vn.edu.ptit.npoj.application.network;

import java.util.UUID;
import java.util.Set;

import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public interface NetworkJudge {

    NetworkChallenge begin(String studentCode, String qCode, ProtocolType protocolType);

    NetworkChallenge beginOneOf(String studentCode, String qCode, Set<ProtocolType> protocolTypes);

    Verdict submitTcp(UUID attemptId, String answer, ProtocolType protocolType);

    Verdict submitUdp(String requestId, String answer, ProtocolType protocolType);

    Verdict submitByRequestId(String requestId, String answer, ProtocolType protocolType);

    Verdict submitCorrelated(
            String studentCode, String qCode, String requestId,
            String answer, ProtocolType protocolType
    );

    Verdict submitCorrelatedOneOf(
            String studentCode, String qCode, String requestId,
            String answer, Set<ProtocolType> protocolTypes
    );

    Verdict submitForCredentials(
            String studentCode, String qCode, String answer, ProtocolType protocolType
    );

    default Verdict submitForCredentialsOneOf(
            String studentCode, String qCode, String answer, Set<ProtocolType> protocolTypes
    ) {
        if (protocolTypes != null && protocolTypes.size() == 1) {
            return submitForCredentials(studentCode, qCode, answer,
                    protocolTypes.iterator().next());
        }
        throw new UnsupportedOperationException("Multiple protocols are not supported");
    }

    void fail(UUID attemptId, Verdict verdict, String errorCode);
}
