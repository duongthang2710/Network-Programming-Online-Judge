package vn.edu.ptit.npoj.application.network;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.application.attempt.AttemptClaimService;
import vn.edu.ptit.npoj.application.attempt.RuntimeQCodeHasher;
import vn.edu.ptit.npoj.application.judge.QuestionHandlerRegistry;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptSnapshot;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.observability.JudgeMetrics;

@Service
public class NetworkJudgeService implements NetworkJudge {

    private final AttemptClaimService claimService;
    private final AttemptRepository attemptRepository;
    private final NetworkAttemptRepository networkRepository;
    private final QuestionHandlerRegistry handlers;
    private final RequestIdGenerator requestIdGenerator;
    private final RuntimeQCodeHasher qCodeHasher;
    private final Clock clock;
    private final JudgeMetrics metrics;

    public NetworkJudgeService(
            AttemptClaimService claimService,
            AttemptRepository attemptRepository,
            NetworkAttemptRepository networkRepository,
            QuestionHandlerRegistry handlers,
            RequestIdGenerator requestIdGenerator,
            RuntimeQCodeHasher qCodeHasher,
            Clock clock,
            JudgeMetrics metrics
    ) {
        this.claimService = claimService;
        this.attemptRepository = attemptRepository;
        this.networkRepository = networkRepository;
        this.handlers = handlers;
        this.requestIdGenerator = requestIdGenerator;
        this.qCodeHasher = qCodeHasher;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Override
    @Transactional
    public NetworkChallenge begin(
            String studentCode,
            String qCode,
            ProtocolType protocolType
    ) {
        return beginOneOf(studentCode, qCode, Set.of(protocolType));
    }

    @Override
    @Transactional
    public NetworkChallenge beginOneOf(
            String studentCode, String qCode, Set<ProtocolType> protocolTypes
    ) {
        if (protocolTypes == null || protocolTypes.isEmpty()) {
            throw failure("PROTOCOL_REQUIRED", "At least one protocol is required");
        }
        String normalizedStudentCode = studentCode == null
                ? ""
                : studentCode.trim().toUpperCase(Locale.ROOT);
        String normalizedQCode = qCode == null ? "" : qCode.trim();
        String qCodeHash = qCodeHasher.hash(normalizedQCode);
        var reusable = protocolTypes.size() == 1
                ? networkRepository.findReusableChallenge(
                        normalizedStudentCode, qCodeHash,
                        protocolTypes.iterator().next(), clock.instant())
                : networkRepository.findReusableChallengeAny(
                        normalizedStudentCode, qCodeHash, protocolTypes, clock.instant());
        if (reusable.isPresent()) {
            var existing = reusable.orElseThrow();
            metrics.challenge(existing.protocolType(), true);
            return new NetworkChallenge(
                    existing.attemptId(),
                    existing.requestId(),
                    existing.payload(),
                    existing.protocolType()
            );
        }
        var attempt = claimService.claim(studentCode, qCode);
        var question = networkRepository.findQuestion(attempt.questionVersionId())
                .orElseThrow(() -> failure("QUESTION_RUNTIME_NOT_FOUND", "Question version is unavailable"));
        var handler = handlers.require(question.alias());
        ProtocolType protocolType = question.protocolType();
        if (!protocolTypes.contains(protocolType) || handler.protocolType() != protocolType) {
            throw failure("PROTOCOL_MISMATCH", "Attempt does not belong to this protocol");
        }

        var generated = handler.generate(attempt.seed());
        String requestId = isCorrelated(protocolType) ? requestIdGenerator.generate() : null;
        boolean stored = networkRepository.storeChallenge(
                attempt.id(), attempt.version(), requestId, generated, clock.instant()
        );
        if (!stored) {
            throw failure("ATTEMPT_STATE_CONFLICT", "Attempt state changed concurrently");
        }
        attemptRepository.appendEvent(
                attempt.id(), "CHALLENGE", "INPUT_GENERATED", clock.instant()
        );
        metrics.challenge(protocolType, false);
        return new NetworkChallenge(
                attempt.id(), requestId, generated.payload(), protocolType
        );
    }

    @Override
    @Transactional
    public Verdict submitTcp(UUID attemptId, String answer, ProtocolType protocolType) {
        return submit(
                networkRepository.findAwaitingById(attemptId), answer, protocolType
        );
    }

    @Override
    @Transactional
    public Verdict submitUdp(String requestId, String answer, ProtocolType protocolType) {
        return submitByRequestId(requestId, answer, protocolType);
    }

    @Override
    @Transactional
    public Verdict submitByRequestId(
            String requestId, String answer, ProtocolType protocolType
    ) {
        return submit(
                networkRepository.findAwaitingByRequestId(requestId), answer, protocolType
        );
    }

    @Override
    @Transactional
    public Verdict submitCorrelated(
            String studentCode, String qCode, String requestId,
            String answer, ProtocolType protocolType
    ) {
        return submitCorrelatedOneOf(studentCode, qCode, requestId, answer, Set.of(protocolType));
    }

    @Override
    @Transactional
    public Verdict submitCorrelatedOneOf(
            String studentCode, String qCode, String requestId,
            String answer, Set<ProtocolType> protocolTypes
    ) {
        String normalizedStudentCode = studentCode == null ? ""
                : studentCode.trim().toUpperCase(Locale.ROOT);
        String normalizedQCode = qCode == null ? "" : qCode.trim();
        var snapshot = networkRepository.findAwaitingByCorrelationAny(
                normalizedStudentCode, qCodeHasher.hash(normalizedQCode), requestId, protocolTypes
        );
        ProtocolType actual = snapshot.map(NetworkAttemptSnapshot::protocolType)
                .orElseGet(() -> protocolTypes.iterator().next());
        return submit(snapshot, answer, actual);
    }

    @Override
    @Transactional
    public Verdict submitForCredentials(
            String studentCode, String qCode, String answer, ProtocolType protocolType
    ) {
        return submitForCredentialsOneOf(studentCode, qCode, answer, Set.of(protocolType));
    }

    @Override
    @Transactional
    public Verdict submitForCredentialsOneOf(
            String studentCode, String qCode, String answer, Set<ProtocolType> protocolTypes
    ) {
        if (protocolTypes == null || protocolTypes.isEmpty()) {
            throw failure("PROTOCOL_REQUIRED", "At least one protocol is required");
        }
        String normalizedStudentCode = studentCode == null ? ""
                : studentCode.trim().toUpperCase(Locale.ROOT);
        String normalizedQCode = qCode == null ? "" : qCode.trim();
        var snapshot = networkRepository.findAwaitingByCredentialsAny(
                normalizedStudentCode, qCodeHasher.hash(normalizedQCode), protocolTypes
        );
        ProtocolType actual = snapshot.map(NetworkAttemptSnapshot::protocolType)
                .orElseGet(() -> protocolTypes.iterator().next());
        return submit(snapshot, answer, actual);
    }

    @Override
    @Transactional
    public void fail(UUID attemptId, Verdict verdict, String errorCode) {
        networkRepository.findAwaitingById(attemptId).ifPresent(snapshot -> {
            if (networkRepository.close(
                    snapshot.attemptId(), snapshot.version(), null,
                    verdict, errorCode, clock.instant()
            )) {
                attemptRepository.appendEvent(
                        attemptId, "TRANSPORT", "ATTEMPT_FAILED", clock.instant()
                );
                metrics.verdict(snapshot.protocolType(), verdict);
            }
        });
    }

    private Verdict submit(
            java.util.Optional<NetworkAttemptSnapshot> optionalSnapshot,
            String answer,
            ProtocolType submittedProtocol
    ) {
        var snapshot = optionalSnapshot.orElse(null);
        if (snapshot == null) {
            metrics.verdict(submittedProtocol, Verdict.REPLAY_REJECTED);
            return Verdict.REPLAY_REJECTED;
        }
        Verdict verdict;
        String errorCode = null;
        var now = clock.instant();
        if (!snapshot.deadlineAt().isAfter(now)) {
            verdict = Verdict.TIMEOUT;
            errorCode = "ATTEMPT_DEADLINE_EXCEEDED";
        } else if (snapshot.protocolType() != submittedProtocol) {
            verdict = Verdict.PROTOCOL_ERROR;
            errorCode = "PROTOCOL_MISMATCH";
        } else {
            verdict = handlers.require(snapshot.alias()).judge(snapshot.expectedAnswer(), answer);
        }

        boolean closed = networkRepository.close(
                snapshot.attemptId(), snapshot.version(), answer, verdict, errorCode, now
        );
        if (!closed) {
            metrics.verdict(snapshot.protocolType(), Verdict.REPLAY_REJECTED);
            return Verdict.REPLAY_REJECTED;
        }
        attemptRepository.appendEvent(
                snapshot.attemptId(), "JUDGE", "ATTEMPT_CLOSED_" + verdict.name(), now
        );
        metrics.verdict(snapshot.protocolType(), verdict);
        return verdict;
    }

    private boolean isCorrelated(ProtocolType protocolType) {
        return switch (protocolType) {
            case UDP_DATA, UDP_STRING, UDP_OBJECT,
                 REST_DATA, REST_CHARACTER, REST_OBJECT, REST_METHOD, REST_HEADER, REST_PATH,
                 GRPC_DATA, GRPC_CHARACTER, GRPC_OBJECT, MIXED -> true;
            default -> false;
        };
    }

    private NetworkJudgeException failure(String code, String message) {
        return new NetworkJudgeException(code, message);
    }
}
