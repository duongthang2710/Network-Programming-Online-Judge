package vn.edu.ptit.npoj.transport.tcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;
import vn.edu.ptit.npoj.transport.support.TcpRawReferenceClient;

class TcpRawServerTest {

    private NetworkJudge judge;
    private TcpRawServer server;

    @BeforeEach
    void setUp() {
        judge = mock(NetworkJudge.class);
        server = new TcpRawServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge
        );
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void referenceClientCompletesQ1511WireFlow() throws Exception {
        var attemptId = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_BYTE_RAW))
                .thenReturn(new NetworkChallenge(
                        attemptId,
                        null,
                        "75,68,12,158,115,63,175,113,189,91,158,56,29,215,122",
                        ProtocolType.TCP_BYTE_RAW
                ));

        int answer = new TcpRawReferenceClient().solve(
                "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY"
        );

        assertThat(answer).isEqualTo(103);
        var answerCaptor = ArgumentCaptor.forClass(String.class);
        verify(judge, timeout(2_000)).submitTcp(
                org.mockito.ArgumentMatchers.eq(attemptId),
                answerCaptor.capture(),
                org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_BYTE_RAW)
        );
        assertThat(answerCaptor.getValue()).isEqualTo("103");
    }

    @Test
    void malformedClientDoesNotStopListener() throws Exception {
        try (var malformed = new Socket("127.0.0.1", server.boundPort())) {
            malformed.getOutputStream().write("bad".getBytes(StandardCharsets.UTF_8));
            malformed.getOutputStream().flush();
        }
        verify(judge, never()).begin(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any()
        );
        assertThat(server.isRunning()).isTrue();
    }

    @Test
    void isolatesFiftyConcurrentReferenceClients() throws Exception {
        server.stop();
        var concurrentJudge = new ConcurrentFakeJudge(50);
        server = new TcpRawServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), concurrentJudge
        );
        server.start();

        try (var clients = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = java.util.stream.IntStream.range(0, 50)
                    .mapToObj(index -> clients.submit(() -> new TcpRawReferenceClient().solve(
                            "127.0.0.1",
                            server.boundPort(),
                            "B21DCCN001",
                            "A%07d".formatted(index)
                    )))
                    .toList();
            for (var future : futures) {
                assertThat(future.get()).isEqualTo(6);
            }
        }
        assertThat(concurrentJudge.completed.await(2, TimeUnit.SECONDS)).isTrue();
        assertThat(concurrentJudge.submissions.get()).isEqualTo(50);
        assertThat(server.isRunning()).isTrue();
    }

    private static final class ConcurrentFakeJudge implements NetworkJudge {

        private final AtomicInteger submissions = new AtomicInteger();
        private final CountDownLatch completed;

        private ConcurrentFakeJudge(int expectedSubmissions) {
            completed = new CountDownLatch(expectedSubmissions);
        }

        @Override
        public NetworkChallenge begin(
                String studentCode,
                String qCode,
                ProtocolType protocolType
        ) {
            return new NetworkChallenge(
                    UUID.randomUUID(), null, "1,2,3", ProtocolType.TCP_BYTE_RAW
            );
        }

        @Override
        public NetworkChallenge beginOneOf(String studentCode, String qCode,
                                            java.util.Set<ProtocolType> protocolTypes) {
            return begin(studentCode, qCode, protocolTypes.iterator().next());
        }

        @Override
        public Verdict submitTcp(UUID attemptId, String answer, ProtocolType protocolType) {
            if ("6".equals(answer)) {
                submissions.incrementAndGet();
                completed.countDown();
                return Verdict.ACCEPTED;
            }
            return Verdict.WRONG_ANSWER;
        }

        @Override
        public Verdict submitUdp(String requestId, String answer, ProtocolType protocolType) {
            return Verdict.PROTOCOL_ERROR;
        }

        @Override
        public Verdict submitByRequestId(String requestId, String answer, ProtocolType protocolType) {
            return Verdict.PROTOCOL_ERROR;
        }

        @Override
        public Verdict submitCorrelated(String studentCode, String qCode, String requestId,
                                        String answer, ProtocolType protocolType) {
            return Verdict.PROTOCOL_ERROR;
        }

        @Override
        public Verdict submitCorrelatedOneOf(String studentCode, String qCode, String requestId,
                                             String answer, java.util.Set<ProtocolType> protocolTypes) {
            return Verdict.PROTOCOL_ERROR;
        }

        @Override
        public Verdict submitForCredentials(
                String studentCode, String qCode, String answer, ProtocolType protocolType
        ) {
            return Verdict.PROTOCOL_ERROR;
        }

        @Override
        public void fail(UUID attemptId, Verdict verdict, String errorCode) {
        }
    }
}
