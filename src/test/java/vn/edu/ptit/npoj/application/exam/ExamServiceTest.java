package vn.edu.ptit.npoj.application.exam;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anySet;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.edu.ptit.npoj.application.attempt.AttemptService;
import vn.edu.ptit.npoj.application.attempt.StartAttemptResult;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.exam.ExamRepository;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamSessionItem;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;
import vn.edu.ptit.npoj.domain.exam.ExamTemplateRandomSlot;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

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

    @Test
    void createsRandomTemplateWithExactlyFiveNormalizedSlotRules() {
        var repository = mock(ExamRepository.class);
        UUID templateId = UUID.randomUUID();
        var created = new ExamTemplate(
                templateId, "RANDOM-01", "Random practice", 3600,
                "AFTER_FINISH", 5, 50
        );
        var rawFilters = List.of(
                new ExamQuestionRandomFilter(" tcp ", "tcp_data"),
                new ExamQuestionRandomFilter("UDP", null),
                new ExamQuestionRandomFilter(null, "rmi_character"),
                new ExamQuestionRandomFilter(null, null),
                new ExamQuestionRandomFilter("WS", "WS_DATA")
        );
        var normalized = List.of(
                new ExamQuestionRandomFilter("TCP", "TCP_DATA"),
                new ExamQuestionRandomFilter("UDP", null),
                new ExamQuestionRandomFilter("RMI", "RMI_CHARACTER"),
                new ExamQuestionRandomFilter(null, null),
                new ExamQuestionRandomFilter("WS", "WS_DATA")
        );
        when(repository.createTemplate(
                "RANDOM-01", "Random practice", 3600, "AFTER_FINISH", NOW
        )).thenReturn(templateId);
        when(repository.addTemplateRandomSlots(templateId, normalized, 10)).thenReturn(5);
        when(repository.findActiveTemplate(templateId)).thenReturn(Optional.of(created));
        var service = new ExamService(
                repository, mock(AttemptService.class), Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThat(service.createTemplate(
                "random-01", "Random practice", 3600, "after_finish",
                "random", List.of(), rawFilters, 10
        )).isSameAs(created);
        verify(repository).addTemplateRandomSlots(templateId, normalized, 10);
    }

    @Test
    void resolvesRandomQuestionsWhenEachUserStartsTheirSession() {
        var repository = mock(ExamRepository.class);
        var attemptService = mock(AttemptService.class);
        UUID firstUserId = UUID.randomUUID();
        UUID secondUserId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        UUID firstSessionId = UUID.randomUUID();
        UUID secondSessionId = UUID.randomUUID();
        var template = new ExamTemplate(
                templateId, "RANDOM-01", "Random practice", 3600,
                "AFTER_FINISH", 5, 50
        );
        var slots = java.util.stream.IntStream.rangeClosed(1, 5)
                .mapToObj(position -> new ExamTemplateRandomSlot(
                        position,
                        new ExamQuestionRandomFilter(position == 1 ? "TCP" : null, null),
                        10
                ))
                .toList();
        var firstSession = new ExamSession(
                firstSessionId, templateId, template.title(), "ACTIVE",
                template.reviewPolicy(), NOW, NOW.plusSeconds(3600), null,
                0, 50, false, List.of()
        );
        var secondSession = new ExamSession(
                secondSessionId, templateId, template.title(), "ACTIVE",
                template.reviewPolicy(), NOW, NOW.plusSeconds(3600), null,
                0, 50, false, List.of()
        );
        when(repository.findActiveTemplate(templateId)).thenReturn(Optional.of(template));
        when(repository.createSession(templateId, firstUserId, NOW, NOW.plusSeconds(3600)))
                .thenReturn(firstSessionId);
        when(repository.createSession(templateId, secondUserId, NOW, NOW.plusSeconds(3600)))
                .thenReturn(secondSessionId);
        when(repository.findTemplateRandomSlots(templateId)).thenReturn(slots);
        when(repository.findRandomQuestionAlias(any(), anySet())).thenReturn(
                Optional.of("JNP-1"), Optional.of("JNP-2"), Optional.of("JNP-3"),
                Optional.of("JNP-4"), Optional.of("JNP-5"), Optional.of("JNP-6"),
                Optional.of("JNP-7"), Optional.of("JNP-8"), Optional.of("JNP-9"),
                Optional.of("JNP-10")
        );
        when(repository.addSessionQuestions(any(UUID.class), anyList())).thenReturn(5);
        when(repository.findSession(firstSessionId, firstUserId, NOW))
                .thenReturn(Optional.of(firstSession));
        when(repository.findSession(secondSessionId, secondUserId, NOW))
                .thenReturn(Optional.of(secondSession));
        var service = new ExamService(repository, attemptService, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.start(firstUserId, templateId)).isSameAs(firstSession);
        assertThat(service.start(secondUserId, templateId)).isSameAs(secondSession);
        @SuppressWarnings("unchecked")
        var selections = ArgumentCaptor.forClass((Class<List<vn.edu.ptit.npoj.domain.exam.ExamSessionQuestionSelection>>) (Class<?>) List.class);
        verify(repository, times(2)).addSessionQuestions(any(UUID.class), selections.capture());
        assertThat(selections.getAllValues()).allSatisfy(items -> {
            assertThat(items).hasSize(5);
            assertThat(items).extracting(item -> item.questionAlias()).doesNotHaveDuplicates();
            assertThat(items).extracting(item -> item.position()).containsExactly(1, 2, 3, 4, 5);
        });
        assertThat(selections.getAllValues().get(0))
                .extracting(item -> item.questionAlias())
                .doesNotContainAnyElementsOf(
                        selections.getAllValues().get(1).stream()
                                .map(item -> item.questionAlias())
                                .toList()
                );
    }

    @Test
    void returnsStatementsDuringExamButHidesThemWhenReviewIsNotAllowed() {
        var repository = mock(ExamRepository.class);
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        var item = new ExamSessionItem(
                1, "JNP-700", "TCP data", "<p>Nội dung đề</p>",
                ProtocolType.TCP_DATA, 10, null, "Ab3dE7xY", null, null
        );
        var active = new ExamSession(
                sessionId, templateId, "Contest", "ACTIVE", "NONE",
                NOW, NOW.plusSeconds(3600), null, 0, 10, false, List.of(item)
        );
        var finished = new ExamSession(
                sessionId, templateId, "Contest", "FINISHED", "NONE",
                NOW, NOW.plusSeconds(3600), NOW.plusSeconds(100),
                0, 10, false, List.of(item)
        );
        when(repository.findSession(sessionId, userId, NOW))
                .thenReturn(Optional.of(active), Optional.of(finished));
        var service = new ExamService(
                repository, mock(AttemptService.class), Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThat(service.session(userId, sessionId).items().get(0).statementHtml())
                .isEqualTo("<p>Nội dung đề</p>");
        assertThat(service.session(userId, sessionId).items().get(0).statementHtml()).isNull();
    }

    @Test
    void updatesAndArchivesContestWithoutDeletingExistingSessions() {
        var repository = mock(ExamRepository.class);
        UUID templateId = UUID.randomUUID();
        var template = new ExamTemplate(
                templateId, "NET-01", "Old title", 3600,
                "AFTER_FINISH", 1, 10
        );
        var updated = new ExamTemplate(
                templateId, "NET-02", "New title", 5400,
                "NONE", 2, 40
        );
        when(repository.findActiveTemplate(templateId))
                .thenReturn(Optional.of(template), Optional.of(updated));
        when(repository.updateTemplate(
                templateId, "NET-02", "New title", 5400, "NONE", NOW
        )).thenReturn(true);
        when(repository.addTemplateQuestions(templateId, List.of("JNP-700", "JNP-701"), 20))
                .thenReturn(2);
        when(repository.archiveTemplate(templateId, NOW)).thenReturn(true);
        var service = new ExamService(
                repository, mock(AttemptService.class), Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThat(service.updateTemplate(
                templateId, "net-02", "New title", 5400, "none",
                "manual", List.of("jnp-700", "jnp-701"), List.of(), 20
        )).isSameAs(updated);
        verify(repository).clearTemplateItems(templateId);
        service.deleteTemplate(templateId);
        verify(repository).archiveTemplate(templateId, NOW);
    }
}
