package vn.edu.ptit.npoj.application.network;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public interface NetworkJudge {

    NetworkChallenge begin(String studentCode, String qCode, ProtocolType protocolType);

    Verdict submitTcp(UUID attemptId, String answer, ProtocolType protocolType);

    Verdict submitUdp(String requestId, String answer, ProtocolType protocolType);

    Verdict submitByRequestId(String requestId, String answer, ProtocolType protocolType);

    Verdict submitCorrelated(
            String studentCode, String qCode, String requestId,
            String answer, ProtocolType protocolType
    );

    Verdict submitForCredentials(
            String studentCode, String qCode, String answer, ProtocolType protocolType
    );

    void fail(UUID attemptId, Verdict verdict, String errorCode);
}
