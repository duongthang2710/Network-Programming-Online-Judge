package vn.edu.ptit.npoj.domain.exam;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamRepository {
    List<ExamTemplate> findActiveTemplates();
    Optional<ExamTemplate> findActiveTemplate(UUID templateId);
    UUID createTemplate(String code, String title, int durationSeconds, String reviewPolicy, Instant now);
    int addTemplateQuestions(UUID templateId, List<String> aliases, int pointsEach);
    UUID createSession(UUID templateId, UUID userId, Instant startedAt, Instant deadlineAt);
    Optional<ExamSession> findSession(UUID sessionId, UUID userId, Instant now);
    List<ExamAccessTarget> findAccessTargets(UUID sessionId, UUID userId, Instant now);
    Optional<ExamAccessTarget> findAccessTarget(UUID sessionId, UUID userId, int position, Instant now);
    boolean attachAccess(UUID sessionId, int position, UUID accessId);
    Optional<String> findItemAlias(UUID sessionId, UUID userId, int position, Instant now);
    boolean attachAttempt(UUID sessionId, int position, UUID attemptId);
    boolean finishSession(UUID sessionId, UUID userId, Instant now);
}
