package vn.edu.ptit.npoj.transport.grpc;

import java.util.Locale;
import java.util.Set;

import GRPC.EnrollmentAnswer;
import GRPC.EnrollmentData;
import GRPC.TypedJudgeRequest;
import GRPC.TypedJudgeResponse;
import GRPC.TypedJudgeServiceGrpc;
import GRPC.TypedSubmitRequest;
import GRPC.TypedSubmitResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class GrpcTypedJudgeService extends TypedJudgeServiceGrpc.TypedJudgeServiceImplBase {
    private static final Set<ProtocolType> TYPED_PROTOCOLS = Set.of(ProtocolType.GRPC_OBJECT);
    private final NetworkJudge judge;
    private final JsonMapper jsonMapper;

    public GrpcTypedJudgeService(NetworkJudge judge, JsonMapper jsonMapper) {
        this.judge = judge;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void requestTyped(TypedJudgeRequest request, StreamObserver<TypedJudgeResponse> observer) {
        try {
            var challenge = judge.beginOneOf(request.getStudentCode(), request.getQuestionAlias(), TYPED_PROTOCOLS);
            var node = jsonMapper.readTree(challenge.payload());
            var enrollment = EnrollmentData.newBuilder()
                    .setStudentId(node.get("studentId").asText())
                    .setGpa(node.get("gpa").asDouble())
                    .setMinGpa(node.get("minGpa").asDouble());
            node.get("completedCourses").forEach(value -> enrollment.addCompletedCourses(value.asText()));
            node.get("requiredCourses").forEach(value -> enrollment.addRequiredCourses(value.asText()));
            observer.onNext(TypedJudgeResponse.newBuilder().setRequestId(challenge.requestId())
                    .setEnrollment(enrollment).build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void submitTyped(TypedSubmitRequest request, StreamObserver<TypedSubmitResponse> observer) {
        if (!request.hasEnrollmentAnswer()) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("EnrollmentAnswer is required").asRuntimeException());
            return;
        }
        EnrollmentAnswer answer = request.getEnrollmentAnswer();
        String canonical = answer.getEligible() + "|" + String.join(",", answer.getMissingCoursesList())
                + "|" + String.format(Locale.ROOT, "%.2f", answer.getGpaGap());
        try {
            Verdict verdict = judge.submitCorrelatedOneOf(request.getStudentCode(),
                    request.getQuestionAlias(), request.getRequestId(), canonical, TYPED_PROTOCOLS);
            observer.onNext(TypedSubmitResponse.newBuilder()
                    .setStatus(verdict == Verdict.ACCEPTED ? "AC" : "WA")
                    .setMessage(verdict.name()).build());
            observer.onCompleted();
        } catch (RuntimeException exception) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).asRuntimeException());
        }
    }
}
