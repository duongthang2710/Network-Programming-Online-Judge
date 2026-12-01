package vn.edu.ptit.npoj.transport.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import GRPC.JudgeRequest;
import GRPC.JudgeServiceGrpc;
import GRPC.SubmitRequest;
import GRPC.TypedJudgeRequest;
import GRPC.TypedJudgeServiceGrpc;
import GRPC.TypedSubmitRequest;
import GRPC.EnrollmentAnswer;
import io.grpc.ManagedChannelBuilder;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.GrpcProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class GrpcServerLifecycleTest {
    @Test
    void genericProtoClientCompletesCorrelatedFlow() {
        var judge = mock(NetworkJudge.class);
        when(judge.beginOneOf(org.mockito.ArgumentMatchers.eq("B21DCCN001"), org.mockito.ArgumentMatchers.eq("Ab3dE7xY"), anySet()))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Rq3dE7xY", "1,2,3,4", ProtocolType.GRPC_DATA));
        when(judge.submitCorrelatedOneOf(org.mockito.ArgumentMatchers.eq("B21DCCN001"), org.mockito.ArgumentMatchers.eq("Ab3dE7xY"), org.mockito.ArgumentMatchers.eq("Rq3dE7xY"), org.mockito.ArgumentMatchers.eq("10"), anySet()))
                .thenReturn(Verdict.ACCEPTED);
        var lifecycle = new GrpcServerLifecycle(new GrpcProperties(true, "127.0.0.1", 0, 65_536),
                new GrpcJudgeService(judge), new GrpcTypedJudgeService(judge, JsonMapper.builder().build()));
        lifecycle.start();
        var channel = ManagedChannelBuilder.forAddress("127.0.0.1", lifecycle.boundPort()).usePlaintext().build();
        try {
            var client = JudgeServiceGrpc.newBlockingStub(channel);
            var challenge = client.request(JudgeRequest.newBuilder().setStudentCode("B21DCCN001").setQuestionAlias("Ab3dE7xY").build());
            assertThat(challenge.getData()).isEqualTo("1,2,3,4");
            var response = client.submit(SubmitRequest.newBuilder().setStudentCode("B21DCCN001")
                    .setQuestionAlias("Ab3dE7xY").setRequestId(challenge.getRequestId()).setAnswer("10").build());
            assertThat(response.getStatus()).isEqualTo("AC");
            verify(judge).submitCorrelatedOneOf(org.mockito.ArgumentMatchers.eq("B21DCCN001"), org.mockito.ArgumentMatchers.eq("Ab3dE7xY"), org.mockito.ArgumentMatchers.eq("Rq3dE7xY"), org.mockito.ArgumentMatchers.eq("10"), anySet());
        } finally {
            channel.shutdownNow();
            lifecycle.stop();
        }
    }

    @Test
    void typedProtoClientUsesEnrollmentOneOf() {
        var judge = mock(NetworkJudge.class);
        String payload = "{\"studentId\":\"SV43206\",\"completedCourses\":[\"NET101\",\"PRJ301\"],\"requiredCourses\":[\"NET101\",\"PRJ301\",\"SWE201\"],\"gpa\":3.61,\"minGpa\":2.50}";
        when(judge.beginOneOf(org.mockito.ArgumentMatchers.eq("B21DCCN001"), org.mockito.ArgumentMatchers.eq("Ab3dE7xY"), anySet()))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Rq3dE7xY", payload, ProtocolType.GRPC_OBJECT));
        when(judge.submitCorrelatedOneOf(org.mockito.ArgumentMatchers.eq("B21DCCN001"), org.mockito.ArgumentMatchers.eq("Ab3dE7xY"), org.mockito.ArgumentMatchers.eq("Rq3dE7xY"), org.mockito.ArgumentMatchers.eq("false|SWE201|0.00"), anySet()))
                .thenReturn(Verdict.ACCEPTED);
        var lifecycle = new GrpcServerLifecycle(new GrpcProperties(true, "127.0.0.1", 0, 65_536),
                new GrpcJudgeService(judge), new GrpcTypedJudgeService(judge, JsonMapper.builder().build()));
        lifecycle.start();
        var channel = ManagedChannelBuilder.forAddress("127.0.0.1", lifecycle.boundPort()).usePlaintext().build();
        try {
            var client = TypedJudgeServiceGrpc.newBlockingStub(channel);
            var challenge = client.requestTyped(TypedJudgeRequest.newBuilder()
                    .setStudentCode("B21DCCN001").setQuestionAlias("Ab3dE7xY").build());
            assertThat(challenge.getEnrollment().getRequiredCoursesList()).containsExactly("NET101", "PRJ301", "SWE201");
            var response = client.submitTyped(TypedSubmitRequest.newBuilder()
                    .setStudentCode("B21DCCN001").setQuestionAlias("Ab3dE7xY")
                    .setRequestId(challenge.getRequestId()).setEnrollmentAnswer(EnrollmentAnswer.newBuilder()
                            .setEligible(false).addMissingCourses("SWE201").setGpaGap(0).build()).build());
            assertThat(response.getStatus()).isEqualTo("AC");
        } finally {
            channel.shutdownNow(); lifecycle.stop();
        }
    }
}
