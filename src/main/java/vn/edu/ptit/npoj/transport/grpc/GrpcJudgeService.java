package vn.edu.ptit.npoj.transport.grpc;

import java.util.Set;

import GRPC.JudgeRequest;
import GRPC.JudgeResponse;
import GRPC.JudgeServiceGrpc;
import GRPC.SubmitRequest;
import GRPC.SubmitResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class GrpcJudgeService extends JudgeServiceGrpc.JudgeServiceImplBase {
    static final Set<ProtocolType> GENERIC_PROTOCOLS = Set.of(
            ProtocolType.GRPC_DATA, ProtocolType.GRPC_CHARACTER, ProtocolType.GRPC_OBJECT);
    private final NetworkJudge judge;

    public GrpcJudgeService(NetworkJudge judge) { this.judge = judge; }

    @Override
    public void request(JudgeRequest request, StreamObserver<JudgeResponse> observer) {
        try {
            var challenge = judge.beginOneOf(request.getStudentCode(), request.getQuestionAlias(), GENERIC_PROTOCOLS);
            observer.onNext(JudgeResponse.newBuilder().setRequestId(challenge.requestId())
                    .setData(challenge.payload()).build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void submit(SubmitRequest request, StreamObserver<SubmitResponse> observer) {
        try {
            Verdict verdict = judge.submitCorrelatedOneOf(request.getStudentCode(),
                    request.getQuestionAlias(), request.getRequestId(), request.getAnswer(), GENERIC_PROTOCOLS);
            observer.onNext(SubmitResponse.newBuilder()
                    .setStatus(verdict == Verdict.ACCEPTED ? "AC" : "WA")
                    .setMessage(verdict.name()).build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }
}
