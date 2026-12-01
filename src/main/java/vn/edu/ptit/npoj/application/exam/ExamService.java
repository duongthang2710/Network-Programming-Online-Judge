package vn.edu.ptit.npoj.application.exam;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.application.attempt.AttemptService;
import vn.edu.ptit.npoj.application.attempt.StartAttemptResult;
import vn.edu.ptit.npoj.domain.exam.ExamRepository;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class ExamService {
    private static final Set<String> POLICIES = Set.of("AFTER_FINISH", "AFTER_DEADLINE", "NONE");
    private final ExamRepository repository;
    private final AttemptService attemptService;
    private final Clock clock;

    public ExamService(ExamRepository repository, AttemptService attemptService, Clock clock) {
        this.repository = repository; this.attemptService = attemptService; this.clock = clock;
    }

    public List<ExamTemplate> templates() { return repository.findActiveTemplates(); }

    @Transactional
    public ExamTemplate createTemplate(
            String code, String title, int durationSeconds, String rawPolicy,
            List<String> rawAliases, int pointsEach
    ) {
        String policy = rawPolicy.toUpperCase(Locale.ROOT);
        if (!POLICIES.contains(policy)) throw conflict("INVALID_REVIEW_POLICY", "Unknown review policy");
        List<String> aliases = rawAliases.stream().map(value -> value.trim().toUpperCase(Locale.ROOT))
                .distinct().toList();
        if (aliases.isEmpty() || aliases.size() != rawAliases.size()) {
            throw conflict("INVALID_EXAM_QUESTIONS", "Question aliases must be non-empty and unique");
        }
        var now = clock.instant();
        UUID id = repository.createTemplate(code.trim().toUpperCase(Locale.ROOT), title.trim(),
                durationSeconds, policy, now);
        if (repository.addTemplateQuestions(id, aliases, pointsEach) != aliases.size()) {
            throw conflict("EXAM_QUESTION_NOT_FOUND", "At least one question alias is unavailable");
        }
        return repository.findActiveTemplate(id).orElseThrow();
    }

    @Transactional
    public ExamSession start(UUID userId, UUID templateId) {
        ExamTemplate template = repository.findActiveTemplate(templateId).orElseThrow(this::notFound);
        if (template.questionCount() == 0) throw conflict("EMPTY_EXAM", "Exam has no questions");
        var now = clock.instant();
        UUID id = repository.createSession(templateId, userId, now, now.plusSeconds(template.durationSeconds()));
        return session(userId, id);
    }

    public ExamSession session(UUID userId, UUID sessionId) {
        return repository.findSession(sessionId, userId, clock.instant()).orElseThrow(this::notFound);
    }

    @Transactional
    public StartAttemptResult startItem(UUID userId, UUID sessionId, int position) {
        String alias = repository.findItemAlias(sessionId, userId, position, clock.instant())
                .orElseThrow(() -> conflict("EXAM_ITEM_UNAVAILABLE", "Exam item is started, closed, or expired"));
        StartAttemptResult attempt = attemptService.start(userId, alias);
        if (!repository.attachAttempt(sessionId, position, attempt.attempt().id())) {
            throw conflict("EXAM_ITEM_ALREADY_STARTED", "Exam item already has an attempt");
        }
        return attempt;
    }

    @Transactional
    public ExamSession finish(UUID userId, UUID sessionId) {
        if (!repository.finishSession(sessionId, userId, clock.instant())) {
            throw conflict("EXAM_NOT_ACTIVE", "Exam is already finished or expired");
        }
        return session(userId, sessionId);
    }

    private ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "EXAM_NOT_FOUND", "Exam does not exist"); }
    private ApiException conflict(String code, String message) { return new ApiException(HttpStatus.CONFLICT, code, message); }
}
