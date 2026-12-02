package vn.edu.ptit.npoj.application.exam;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.application.attempt.AttemptService;
import vn.edu.ptit.npoj.application.attempt.StartAttemptResult;
import vn.edu.ptit.npoj.application.attempt.QuestionAccessService;
import vn.edu.ptit.npoj.domain.exam.ExamRepository;
import vn.edu.ptit.npoj.domain.exam.AdminExamTemplate;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamSessionItem;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;
import vn.edu.ptit.npoj.domain.exam.ExamSessionQuestionSelection;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class ExamService {
    private static final Set<String> POLICIES = Set.of("AFTER_FINISH", "AFTER_DEADLINE", "NONE");
    private static final Set<String> SELECTION_MODES = Set.of("MANUAL", "RANDOM");
    private static final int RANDOM_QUESTION_COUNT = 5;
    private static final Set<String> PROTOCOL_FAMILIES = Arrays.stream(ProtocolType.values())
            .map(type -> type.name().split("_", 2)[0])
            .collect(Collectors.toUnmodifiableSet());
    private final ExamRepository repository;
    private final AttemptService attemptService;
    private final QuestionAccessService questionAccessService;
    private final Clock clock;

    @Autowired
    public ExamService(
            ExamRepository repository,
            AttemptService attemptService,
            QuestionAccessService questionAccessService,
            Clock clock
    ) {
        this.repository = repository;
        this.attemptService = attemptService;
        this.questionAccessService = questionAccessService;
        this.clock = clock;
    }

    ExamService(ExamRepository repository, AttemptService attemptService, Clock clock) {
        this(repository, attemptService, null, clock);
    }

    public List<ExamTemplate> templates() { return repository.findActiveTemplates(); }

    public List<AdminExamTemplate> adminTemplates() {
        return repository.findActiveTemplates().stream().map(template -> {
            var aliases = repository.findTemplateQuestionAliases(template.id());
            var slots = repository.findTemplateRandomSlots(template.id());
            String selectionMode = slots.isEmpty() ? "MANUAL" : "RANDOM";
            int pointsEach = slots.isEmpty()
                    ? template.questionCount() == 0 ? 10 : template.totalPoints() / template.questionCount()
                    : slots.get(0).points();
            return new AdminExamTemplate(
                    template.id(), template.code(), template.title(), template.durationSeconds(),
                    template.reviewPolicy(), template.questionCount(), template.totalPoints(),
                    selectionMode, aliases, slots, pointsEach
            );
        }).toList();
    }

    @Transactional
    public ExamTemplate createTemplate(
            String code, String title, int durationSeconds, String rawPolicy,
            List<String> rawAliases, int pointsEach
    ) {
        return createTemplate(
                code, title, durationSeconds, rawPolicy, "MANUAL",
                rawAliases, List.of(), pointsEach
        );
    }

    @Transactional
    public ExamTemplate createTemplate(
            String code,
            String title,
            int durationSeconds,
            String rawPolicy,
            String rawSelectionMode,
            List<String> rawAliases,
            List<ExamQuestionRandomFilter> rawRandomFilters,
            int pointsEach
    ) {
        String policy = rawPolicy.toUpperCase(Locale.ROOT);
        if (!POLICIES.contains(policy)) throw conflict("INVALID_REVIEW_POLICY", "Unknown review policy");
        String selectionMode = rawSelectionMode == null || rawSelectionMode.isBlank()
                ? "MANUAL"
                : rawSelectionMode.trim().toUpperCase(Locale.ROOT);
        if (!SELECTION_MODES.contains(selectionMode)) {
            throw conflict("INVALID_EXAM_SELECTION_MODE", "Selection mode must be MANUAL or RANDOM");
        }
        List<String> aliases = normalizeManualAliases(rawAliases, selectionMode);
        List<ExamQuestionRandomFilter> randomFilters = normalizeRandomFilters(
                rawRandomFilters,
                selectionMode
        );
        var now = clock.instant();
        UUID id = repository.createTemplate(code.trim().toUpperCase(Locale.ROOT), title.trim(),
                durationSeconds, policy, now);
        int inserted = "RANDOM".equals(selectionMode)
                ? repository.addTemplateRandomSlots(id, randomFilters, pointsEach)
                : repository.addTemplateQuestions(id, aliases, pointsEach);
        int expected = "RANDOM".equals(selectionMode) ? randomFilters.size() : aliases.size();
        if (inserted != expected) {
            throw conflict("EXAM_QUESTION_NOT_FOUND", "At least one question alias is unavailable");
        }
        return repository.findActiveTemplate(id).orElseThrow();
    }

    @Transactional
    public ExamTemplate updateTemplate(
            UUID templateId,
            String code,
            String title,
            int durationSeconds,
            String rawPolicy,
            String rawSelectionMode,
            List<String> rawAliases,
            List<ExamQuestionRandomFilter> rawRandomFilters,
            int pointsEach
    ) {
        repository.findActiveTemplate(templateId).orElseThrow(this::notFound);
        String policy = rawPolicy.toUpperCase(Locale.ROOT);
        if (!POLICIES.contains(policy)) throw conflict("INVALID_REVIEW_POLICY", "Unknown review policy");
        String selectionMode = rawSelectionMode == null || rawSelectionMode.isBlank()
                ? "MANUAL"
                : rawSelectionMode.trim().toUpperCase(Locale.ROOT);
        if (!SELECTION_MODES.contains(selectionMode)) {
            throw conflict("INVALID_EXAM_SELECTION_MODE", "Selection mode must be MANUAL or RANDOM");
        }
        List<String> aliases = normalizeManualAliases(rawAliases, selectionMode);
        List<ExamQuestionRandomFilter> randomFilters = normalizeRandomFilters(
                rawRandomFilters, selectionMode
        );
        var now = clock.instant();
        if (!repository.updateTemplate(
                templateId,
                code.trim().toUpperCase(Locale.ROOT),
                title.trim(),
                durationSeconds,
                policy,
                now
        )) throw notFound();
        repository.clearTemplateItems(templateId);
        int inserted = "RANDOM".equals(selectionMode)
                ? repository.addTemplateRandomSlots(templateId, randomFilters, pointsEach)
                : repository.addTemplateQuestions(templateId, aliases, pointsEach);
        int expected = "RANDOM".equals(selectionMode) ? randomFilters.size() : aliases.size();
        if (inserted != expected) {
            throw conflict("EXAM_QUESTION_NOT_FOUND", "At least one question alias is unavailable");
        }
        return repository.findActiveTemplate(templateId).orElseThrow(this::notFound);
    }

    @Transactional
    public void deleteTemplate(UUID templateId) {
        if (!repository.archiveTemplate(templateId, clock.instant())) throw notFound();
    }

    @Transactional
    public ExamSession start(UUID userId, UUID templateId) {
        ExamTemplate template = repository.findActiveTemplate(templateId).orElseThrow(this::notFound);
        if (template.questionCount() == 0) throw conflict("EMPTY_EXAM", "Exam has no questions");
        var now = clock.instant();
        UUID id = repository.createSession(templateId, userId, now, now.plusSeconds(template.durationSeconds()));
        provisionRandomQuestions(templateId, id);
        provisionAccesses(userId, id, now);
        return session(userId, id);
    }

    private void provisionRandomQuestions(UUID templateId, UUID sessionId) {
        var slots = repository.findTemplateRandomSlots(templateId);
        if (slots.isEmpty()) return;
        var excludedAliases = new HashSet<String>();
        var selections = new ArrayList<ExamSessionQuestionSelection>();
        for (var slot : slots) {
            String alias = repository.findRandomQuestionAlias(slot.filter(), excludedAliases)
                    .orElseThrow(() -> conflict(
                            "RANDOM_EXAM_QUESTION_UNAVAILABLE",
                            "No unique question is available for random slot " + slot.position()
                    ));
            excludedAliases.add(alias);
            selections.add(new ExamSessionQuestionSelection(
                    slot.position(), alias, slot.points()
            ));
        }
        if (repository.addSessionQuestions(sessionId, selections) != selections.size()) {
            throw conflict(
                    "RANDOM_EXAM_QUESTION_UNAVAILABLE",
                    "Could not allocate every random question"
            );
        }
    }

    private List<String> normalizeManualAliases(
            List<String> rawAliases,
            String selectionMode
    ) {
        List<String> source = rawAliases == null ? List.of() : rawAliases;
        if ("RANDOM".equals(selectionMode)) {
            if (!source.isEmpty()) {
                throw conflict(
                        "INVALID_EXAM_QUESTIONS",
                        "Random contests cannot also contain manual aliases"
                );
            }
            return List.of();
        }
        List<String> aliases = source.stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        if (aliases.isEmpty() || aliases.size() != source.size()) {
            throw conflict(
                    "INVALID_EXAM_QUESTIONS",
                    "Question aliases must be non-empty and unique"
            );
        }
        return aliases;
    }

    private List<ExamQuestionRandomFilter> normalizeRandomFilters(
            List<ExamQuestionRandomFilter> rawFilters,
            String selectionMode
    ) {
        List<ExamQuestionRandomFilter> source = rawFilters == null ? List.of() : rawFilters;
        if ("MANUAL".equals(selectionMode)) {
            if (!source.isEmpty()) {
                throw conflict(
                        "INVALID_RANDOM_QUESTION_SLOTS",
                        "Manual contests cannot also contain random slots"
                );
            }
            return List.of();
        }
        if (source.size() != RANDOM_QUESTION_COUNT) {
            throw conflict(
                    "INVALID_RANDOM_QUESTION_SLOTS",
                    "Random contests must contain exactly 5 question slots"
            );
        }
        return source.stream().map(this::normalizeRandomFilter).toList();
    }

    private ExamQuestionRandomFilter normalizeRandomFilter(ExamQuestionRandomFilter rawFilter) {
        String family = normalizeOptional(rawFilter.protocolFamily());
        String protocol = normalizeOptional(rawFilter.protocolType());
        if (family != null && !PROTOCOL_FAMILIES.contains(family)) {
            throw conflict("INVALID_RANDOM_QUESTION_FILTER", "Unknown protocol family");
        }
        if (protocol != null) {
            try {
                ProtocolType.valueOf(protocol);
            } catch (IllegalArgumentException exception) {
                throw conflict("INVALID_RANDOM_QUESTION_FILTER", "Unknown protocol type");
            }
            String inferredFamily = protocol.split("_", 2)[0];
            if (family == null) family = inferredFamily;
            if (!family.equals(inferredFamily)) {
                throw conflict(
                        "INVALID_RANDOM_QUESTION_FILTER",
                        "Protocol type does not belong to protocol family"
                );
            }
        }
        return new ExamQuestionRandomFilter(family, protocol);
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim().toUpperCase(Locale.ROOT);
    }

    private void provisionAccesses(UUID userId, UUID sessionId, java.time.Instant now) {
        if (questionAccessService == null) return;
        for (var target : repository.findAccessTargets(sessionId, userId, now)) {
            var access = questionAccessService.exam(userId, target);
            if (!repository.attachAccess(sessionId, target.position(), access.id())) {
                throw conflict("EXAM_QCODE_ALLOCATION_FAILED", "Could not attach qCode to exam item");
            }
        }
    }

    public ExamSession session(UUID userId, UUID sessionId) {
        ExamSession session = repository.findSession(sessionId, userId, clock.instant())
                .orElseThrow(this::notFound);
        if ("ACTIVE".equals(session.state()) || session.reviewAllowed()) return session;
        var hiddenItems = session.items().stream().map(item -> new ExamSessionItem(
                item.position(), item.questionAlias(), item.questionTitle(), null,
                item.protocolType(), item.points(), item.questionAccessId(), item.qCode(),
                item.attemptId(), item.verdict()
        )).toList();
        return new ExamSession(
                session.id(), session.templateId(), session.templateTitle(), session.state(),
                session.reviewPolicy(), session.startedAt(), session.deadlineAt(), session.finishedAt(),
                session.score(), session.totalPoints(), session.reviewAllowed(), hiddenItems
        );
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
    public ExamItemAccessResult accessItem(UUID userId, UUID sessionId, int position) {
        var target = repository.findAccessTarget(sessionId, userId, position, clock.instant())
                .orElseThrow(() -> conflict("EXAM_ITEM_UNAVAILABLE", "Exam item is closed or expired"));
        var access = questionAccessService.exam(userId, target);
        if (!repository.attachAccess(sessionId, position, access.id())) {
            throw conflict("EXAM_QCODE_ALLOCATION_FAILED", "Could not attach qCode to exam item");
        }
        return new ExamItemAccessResult(target, access);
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
