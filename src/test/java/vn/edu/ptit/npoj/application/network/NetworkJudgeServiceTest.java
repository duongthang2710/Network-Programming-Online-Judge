package vn.edu.ptit.npoj.application.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.attempt.AttemptClaimService;
import vn.edu.ptit.npoj.application.attempt.RuntimeQCodeHasher;
import vn.edu.ptit.npoj.application.judge.Q1511Handler;
import vn.edu.ptit.npoj.application.judge.Q1612Handler;
import vn.edu.ptit.npoj.application.judge.QuestionHandlerRegistry;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptSnapshot;
import vn.edu.ptit.npoj.domain.attempt.QuestionRuntimeDescriptor;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.observability.JudgeMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

class NetworkJudgeServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");

    @Test
    void beginsAndClosesRepresentativeAttempt() {
        var claimService = mock(AttemptClaimService.class);
        var attempts = mock(AttemptRepository.class);
        var network = mock(NetworkAttemptRepository.class);
        var requestIds = mock(RequestIdGenerator.class);
        var attemptId = UUID.randomUUID();
        var questionVersionId = UUID.randomUUID();
        var attempt = new Attempt(
                attemptId, UUID.randomUUID(), questionVersionId, "hash",
                AttemptState.CLIENT_IDENTIFIED, null, 42L, NOW, NOW,
                NOW.plusSeconds(600), null, 1
        );
        when(claimService.claim("B21DCCN001", "Ab3dE7xY")).thenReturn(attempt);
        when(network.findQuestion(questionVersionId)).thenReturn(Optional.of(
                new QuestionRuntimeDescriptor(questionVersionId, "Q1511", ProtocolType.TCP_BYTE_RAW)
        ));
        when(network.storeChallenge(eq(attemptId), eq(1), isNull(), any(), eq(NOW)))
                .thenReturn(true);
        var handler = new Q1511Handler();
        var service = new NetworkJudgeService(
                claimService,
                attempts,
                network,
                new QuestionHandlerRegistry(List.of(handler)),
                requestIds,
                new RuntimeQCodeHasher(),
                Clock.fixed(NOW, ZoneOffset.UTC),
                new JudgeMetrics(new SimpleMeterRegistry())
        );

        var challenge = service.begin(
                "B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_BYTE_RAW
        );
        String expected = handler.generate(42L).expectedAnswer();
        var snapshot = new NetworkAttemptSnapshot(
                attemptId, "Q1511", ProtocolType.TCP_BYTE_RAW,
                expected, NOW.plusSeconds(600), 2
        );
        when(network.findAwaitingById(attemptId)).thenReturn(Optional.of(snapshot));
        when(network.close(attemptId, 2, expected, Verdict.ACCEPTED, null, NOW)).thenReturn(true);

        assertThat(challenge.payload()).isEqualTo(handler.generate(42L).payload());
        assertThat(service.submitTcp(attemptId, expected, ProtocolType.TCP_BYTE_RAW))
                .isEqualTo(Verdict.ACCEPTED);
        verify(network).close(attemptId, 2, expected, Verdict.ACCEPTED, null, NOW);
    }

    @Test
    void rejectsSecondSubmissionWithoutChangingTerminalVerdict() {
        var network = mock(NetworkAttemptRepository.class);
        var service = new NetworkJudgeService(
                mock(AttemptClaimService.class),
                mock(AttemptRepository.class),
                network,
                new QuestionHandlerRegistry(List.of(new Q1511Handler())),
                mock(RequestIdGenerator.class),
                new RuntimeQCodeHasher(),
                Clock.fixed(NOW, ZoneOffset.UTC),
                new JudgeMetrics(new SimpleMeterRegistry())
        );
        var id = UUID.randomUUID();
        when(network.findAwaitingById(id)).thenReturn(Optional.empty());

        assertThat(service.submitTcp(id, "0", ProtocolType.TCP_BYTE_RAW))
                .isEqualTo(Verdict.REPLAY_REJECTED);
    }

    @Test
    void startsAFreshChallengeForEveryNewHandshake() {
        var claimService = mock(AttemptClaimService.class);
        var network = mock(NetworkAttemptRepository.class);
        var hasher = new RuntimeQCodeHasher();
        var firstId = UUID.randomUUID();
        var secondId = UUID.randomUUID();
        var questionVersionId = UUID.randomUUID();
        var firstAttempt = new Attempt(firstId, UUID.randomUUID(), questionVersionId, "hash",
                AttemptState.CLIENT_IDENTIFIED, null, 1L, NOW, NOW,
                NOW.plusSeconds(600), null, 1);
        var secondAttempt = new Attempt(secondId, UUID.randomUUID(), questionVersionId, "hash",
                AttemptState.CLIENT_IDENTIFIED, null, 2L, NOW, NOW,
                NOW.plusSeconds(600), null, 1);
        when(claimService.claim("b21dccn001", "Ab3dE7xY"))
                .thenReturn(firstAttempt, secondAttempt);
        when(network.findQuestion(questionVersionId)).thenReturn(Optional.of(
                new QuestionRuntimeDescriptor(questionVersionId, "Q1612", ProtocolType.UDP_DATA)));
        when(network.storeChallenge(any(), eq(1), any(), any(), eq(NOW))).thenReturn(true);
        var requestIds = mock(RequestIdGenerator.class);
        when(requestIds.generate()).thenReturn("FirstReq", "SecondRq");
        var service = new NetworkJudgeService(
                claimService,
                mock(AttemptRepository.class),
                network,
                new QuestionHandlerRegistry(List.of(new Q1612Handler())),
                requestIds,
                hasher,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new JudgeMetrics(new SimpleMeterRegistry())
        );

        var first = service.begin(
                "b21dccn001", "Ab3dE7xY", ProtocolType.UDP_DATA
        );
        var second = service.begin(
                "b21dccn001", "Ab3dE7xY", ProtocolType.UDP_DATA
        );

        assertThat(first.attemptId()).isEqualTo(firstId);
        assertThat(second.attemptId()).isEqualTo(secondId);
        assertThat(first.requestId()).isNotEqualTo(second.requestId());
        assertThat(first.payload()).isNotEqualTo(second.payload());
    }

    @Test
    void submitsCredentialBoundAttemptAcrossCompatibleProtocolFamily() {
        var network = mock(NetworkAttemptRepository.class);
        var attempts = mock(AttemptRepository.class);
        var handler = mock(QuestionHandler.class);
        var hasher = new RuntimeQCodeHasher();
        var protocols = Set.of(ProtocolType.SOAP_CHARACTER, ProtocolType.WS_CHARACTER);
        var attemptId = UUID.randomUUID();
        var snapshot = new NetworkAttemptSnapshot(attemptId, "SOAP_TEST",
                ProtocolType.WS_CHARACTER, "answer", NOW.plusSeconds(60), 2);
        when(handler.alias()).thenReturn("SOAP_TEST");
        when(handler.judge("answer", "answer")).thenReturn(Verdict.ACCEPTED);
        when(network.findAwaitingByCredentialsAny(
                "B21DCCN001", hasher.hash("CharCode"), protocols))
                .thenReturn(Optional.of(snapshot));
        when(network.close(attemptId, 2, "answer", Verdict.ACCEPTED, null, NOW)).thenReturn(true);
        var service = new NetworkJudgeService(
                mock(AttemptClaimService.class), attempts, network,
                new QuestionHandlerRegistry(List.of(handler)), mock(RequestIdGenerator.class),
                hasher, Clock.fixed(NOW, ZoneOffset.UTC),
                new JudgeMetrics(new SimpleMeterRegistry()));

        assertThat(service.submitForCredentialsOneOf(
                "b21dccn001", "CharCode", "answer", protocols))
                .isEqualTo(Verdict.ACCEPTED);
        verify(network).close(attemptId, 2, "answer", Verdict.ACCEPTED, null, NOW);
    }
}
