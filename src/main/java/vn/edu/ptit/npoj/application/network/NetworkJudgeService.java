package vn.edu.ptit.npoj.application.network;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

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

@Service
public class NetworkJudgeService implements NetworkJudge {

    private final AttemptClaimService claimService;
    private final AttemptRepository attemptRepository;
    private final NetworkAttemptRepository networkRepository;
    private final QuestionHandlerRegistry handlers;
    private final RequestIdGenerator requestIdGenerator;
    private final RuntimeQCodeHasher qCodeHasher;
    private final Clock clock;

    public NetworkJudgeService(
            AttemptClaimService claimService,
            AttemptRepository attemptRepository,
            NetworkAttemptRepository networkRepository,
            QuestionHandlerRegistry handlers,
            RequestIdGenerator requestIdGenerator,
            RuntimeQCodeHasher qCodeHasher,
            Clock clock
    ) {
        this.claimService = claimService;
        this.attemptRepository = attemptRepository;
        this.networkRepository = networkRepository;
        this.handlers = handlers;
        this.requestIdGenerator = requestIdGenerator;
        this.qCodeHasher = qCodeHasher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public NetworkChallenge begin(
            String studentCode,
            String qCode,
            ProtocolType protocolType
    ) {
        if (isUdp(protocolType)) {
            String normalizedStudentCode = studentCode == null
                    ? ""
                    : studentCode.trim().toUpperCase(Locale.ROOT);
            String normalizedQCode = qCode == null ? "" : qCode.trim();
            var reusable = networkRepository.findReusableChallenge(
                    normalizedStudentCode,
                    qCodeHasher.hash(normalizedQCode),
                    protocolType,
                    clock.instant()
            );
            if (reusable.isPresent()) {
                var existing = reusable.orElseThrow();
                return new NetworkChallenge(
                        existing.attemptId(),
                        existing.requestId(),
                        existing.payload(),
                        existing.protocolType()
                );
            }
        }
        var attempt = claimService.claim(studentCode, qCode);
        var question = networkRepository.findQuestion(attempt.questionVersionId())
                .orElseThrow(() -> failure("QUESTION_RUNTIME_NOT_FOUND", "Question version is unavailable"));
        var handler = handlers.require(question.alias());
        if (question.protocolType() != protocolType || handler.protocolType() != protocolType) {
            throw failure("PROTOCOL_MISMATCH", "Attempt does not belong to this protocol");
        }

        var generated = handler.generate(attempt.seed());
        String requestId = isUdp(protocolType) ? requestIdGenerator.generate() : null;
        boolean stored = networkRepository.storeChallenge(
                attempt.id(), attempt.version(), requestId, generated, clock.instant()
        );
        if (!stored) {
            throw failure("ATTEMPT_STATE_CONFLICT", "Attempt state changed concurrently");
        }
        attemptRepository.appendEvent(
                attempt.id(), "CHALLENGE", "INPUT_GENERATED", clock.instant()
        );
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
        return submit(
                networkRepository.findAwaitingByRequestId(requestId), answer, protocolType
        );
    }

    @Override
    @Transactional
    public Verdict submitForCredentials(
            String studentCode, String qCode, String answer, ProtocolType protocolType
    ) {
        String normalizedStudentCode = studentCode == null ? ""
                : studentCode.trim().toUpperCase(Locale.ROOT);
        String normalizedQCode = qCode == null ? "" : qCode.trim();
        return submit(networkRepository.findAwaitingByCredentials(
                normalizedStudentCode, qCodeHasher.hash(normalizedQCode), protocolType
        ), answer, protocolType);
    }

    @Override
    @Transactional
    public void fail(UUID attemptId, Verdict verdict, String errorCode) {
        networkRepository.findAwaitingById(attemptId).ifPresent(snapshot -> {
            if (networkRepository.close(
                    snapshot.attemptId(), snapshot.version(), verdict, errorCode, clock.instant()
            )) {
                attemptRepository.appendEvent(
                        attemptId, "TRANSPORT", "ATTEMPT_FAILED", clock.instant()
                );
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
                snapshot.attemptId(), snapshot.version(), verdict, errorCode, now
        );
        if (!closed) {
            return Verdict.REPLAY_REJECTED;
        }
        attemptRepository.appendEvent(
                snapshot.attemptId(), "JUDGE", "ATTEMPT_CLOSED_" + verdict.name(), now
        );
        return verdict;
    }

    private boolean isUdp(ProtocolType protocolType) {
        return protocolType == ProtocolType.UDP_DATA
                || protocolType == ProtocolType.UDP_STRING
                || protocolType == ProtocolType.UDP_OBJECT;
    }

    private NetworkJudgeException failure(String code, String message) {
        return new NetworkJudgeException(code, message);
    }
}
