package vn.edu.ptit.npoj.domain.exam;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;

public interface ExamRepository {
    List<ExamTemplate> findActiveTemplates();
    Optional<ExamTemplate> findActiveTemplate(UUID templateId);
    List<String> findTemplateQuestionAliases(UUID templateId);
    UUID createTemplate(String code, String title, int durationSeconds, String reviewPolicy, Instant now);
    boolean updateTemplate(
            UUID templateId,
            String code,
            String title,
            int durationSeconds,
            String reviewPolicy,
            Instant now
    );
    void clearTemplateItems(UUID templateId);
    boolean archiveTemplate(UUID templateId, Instant now);
    int addTemplateQuestions(UUID templateId, List<String> aliases, int pointsEach);
    int addTemplateRandomSlots(
            UUID templateId,
            List<ExamQuestionRandomFilter> filters,
            int pointsEach
    );
    List<ExamTemplateRandomSlot> findTemplateRandomSlots(UUID templateId);
    Optional<String> findRandomQuestionAlias(
            ExamQuestionRandomFilter filter,
            Set<String> excludedAliases
    );
    int addSessionQuestions(
            UUID sessionId,
            List<ExamSessionQuestionSelection> selections
    );
    UUID createSession(UUID templateId, UUID userId, Instant startedAt, Instant deadlineAt);
    Optional<ExamSession> findSession(UUID sessionId, UUID userId, Instant now);
    List<ExamAccessTarget> findAccessTargets(UUID sessionId, UUID userId, Instant now);
    Optional<ExamAccessTarget> findAccessTarget(UUID sessionId, UUID userId, int position, Instant now);
    boolean attachAccess(UUID sessionId, int position, UUID accessId);
    Optional<String> findItemAlias(UUID sessionId, UUID userId, int position, Instant now);
    boolean attachAttempt(UUID sessionId, int position, UUID attemptId);
    boolean finishSession(UUID sessionId, UUID userId, Instant now);
}
