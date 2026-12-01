package vn.edu.ptit.npoj.application.exam;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.attempt.AttemptService;
import vn.edu.ptit.npoj.application.attempt.StartAttemptResult;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.exam.ExamRepository;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;

class ExamServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void startsTimedSessionFromActiveTemplate() {
        var repository = mock(ExamRepository.class);
        var attemptService = mock(AttemptService.class);
        UUID userId = UUID.randomUUID(); UUID templateId = UUID.randomUUID(); UUID sessionId = UUID.randomUUID();
        var template = new ExamTemplate(templateId, "NET-01", "Network basics", 3600,
                "AFTER_FINISH", 2, 20);
        var session = new ExamSession(sessionId, templateId, template.title(), "ACTIVE",
                template.reviewPolicy(), NOW, NOW.plusSeconds(3600), null, 0, 20, false, List.of());
        when(repository.findActiveTemplate(templateId)).thenReturn(Optional.of(template));
        when(repository.createSession(templateId, userId, NOW, NOW.plusSeconds(3600))).thenReturn(sessionId);
        when(repository.findSession(sessionId, userId, NOW)).thenReturn(Optional.of(session));
        var service = new ExamService(repository, attemptService, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.start(userId, templateId)).isSameAs(session);
        verify(repository).createSession(templateId, userId, NOW, NOW.plusSeconds(3600));
    }

    @Test
    void linksExactlyOneAttemptToExamItem() {
        var repository = mock(ExamRepository.class);
        var attemptService = mock(AttemptService.class);
        UUID userId = UUID.randomUUID(); UUID sessionId = UUID.randomUUID(); UUID attemptId = UUID.randomUUID();
        var attempt = new Attempt(attemptId, userId, UUID.randomUUID(), "hash", AttemptState.TOKEN_ISSUED,
                null, 1L, NOW, NOW, NOW.plusSeconds(600), null, 0);
        when(repository.findItemAlias(sessionId, userId, 1, NOW)).thenReturn(Optional.of("JNP-700"));
        when(attemptService.start(userId, "JNP-700")).thenReturn(new StartAttemptResult(attempt, "Ab3dE7xY"));
        when(repository.attachAttempt(sessionId, 1, attemptId)).thenReturn(true);
        var service = new ExamService(repository, attemptService, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.startItem(userId, sessionId, 1).runtimeQCode()).isEqualTo("Ab3dE7xY");
        verify(repository).attachAttempt(sessionId, 1, attemptId);
    }
}
