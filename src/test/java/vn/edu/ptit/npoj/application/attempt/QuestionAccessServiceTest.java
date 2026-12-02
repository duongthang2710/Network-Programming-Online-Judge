package vn.edu.ptit.npoj.application.attempt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.question.QuestionCatalogService;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccess;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccessRepository;
import vn.edu.ptit.npoj.domain.exam.ExamAccessTarget;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionDetail;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;
import vn.edu.ptit.npoj.domain.question.QuestionSummary;

class QuestionAccessServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-02T06:00:00Z");

    @Test
    void createsStablePracticeScopeForTheCurrentQuestionVersion() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(QuestionAccessRepository.class);
        var generator = mock(RuntimeQCodeGenerator.class);
        var hasher = new RuntimeQCodeHasher();
        UUID userId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        var question = new QuestionDetail(UUID.randomUUID(), versionId, 1, 1511,
                "Q1511", "Test", "<p>Test</p>", ProtocolType.TCP_BYTE_RAW,
                "EASY", QuestionSupportStatus.SUPPORTED);
        when(catalog.getByAlias("Q1511")).thenReturn(question);
        when(repository.find(userId, versionId, "PRACTICE")).thenReturn(Optional.empty());
        when(generator.generate()).thenReturn("Ab3dE7xY");
        when(repository.create(any(QuestionAccess.class))).thenAnswer(call -> call.getArgument(0));
        var service = new QuestionAccessService(catalog, repository, generator, hasher,
                Clock.fixed(NOW, ZoneOffset.UTC));

        var access = service.practice(userId, "Q1511");

        assertThat(access.scopeType()).isEqualTo("PRACTICE");
        assertThat(access.scopeKey()).isEqualTo("PRACTICE");
        assertThat(access.qCode()).isEqualTo("Ab3dE7xY");
        assertThat(access.validUntil()).isNull();
        assertThat(access.qCodeHash()).isEqualTo(hasher.hash("Ab3dE7xY"));
    }

    @Test
    void givesTheSameQuestionDifferentCodesInDifferentExamSessions() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(QuestionAccessRepository.class);
        var generator = mock(RuntimeQCodeGenerator.class);
        UUID userId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        UUID firstSession = UUID.randomUUID();
        UUID secondSession = UUID.randomUUID();
        String firstScope = "EXAM:" + firstSession + ":1";
        String secondScope = "EXAM:" + secondSession + ":1";
        when(repository.find(userId, versionId, firstScope)).thenReturn(Optional.empty());
        when(repository.find(userId, versionId, secondScope)).thenReturn(Optional.empty());
        when(generator.generate()).thenReturn("ExamA123", "ExamB456");
        when(repository.create(any(QuestionAccess.class))).thenAnswer(call -> call.getArgument(0));
        var service = new QuestionAccessService(catalog, repository, generator,
                new RuntimeQCodeHasher(), Clock.fixed(NOW, ZoneOffset.UTC));
        var deadline = NOW.plusSeconds(3600);
        var firstTarget = new ExamAccessTarget(firstSession, 1, versionId,
                "Q1511", "Test", ProtocolType.TCP_BYTE_RAW, deadline);
        var secondTarget = new ExamAccessTarget(secondSession, 1, versionId,
                "Q1511", "Test", ProtocolType.TCP_BYTE_RAW, deadline);

        var first = service.exam(userId, firstTarget);
        var second = service.exam(userId, secondTarget);

        assertThat(first.qCode()).isEqualTo("ExamA123");
        assertThat(second.qCode()).isEqualTo("ExamB456");
        assertThat(first.scopeKey()).isNotEqualTo(second.scopeKey());
        assertThat(first.validUntil()).isEqualTo(deadline);
    }

    @Test
    void allocatesStablePracticeCodesForAQuestionPage() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(QuestionAccessRepository.class);
        var generator = mock(RuntimeQCodeGenerator.class);
        UUID userId = UUID.randomUUID();
        UUID firstVersion = UUID.randomUUID();
        UUID secondVersion = UUID.randomUUID();
        when(repository.find(userId, firstVersion, "PRACTICE")).thenReturn(Optional.empty());
        when(repository.find(userId, secondVersion, "PRACTICE")).thenReturn(Optional.empty());
        when(generator.generate()).thenReturn("ListA123", "ListB456");
        when(repository.create(any(QuestionAccess.class))).thenAnswer(call -> call.getArgument(0));
        var service = new QuestionAccessService(catalog, repository, generator,
                new RuntimeQCodeHasher(), Clock.fixed(NOW, ZoneOffset.UTC));
        var questions = List.of(
                new QuestionSummary(UUID.randomUUID(), firstVersion, 1, "JNP-1", "First",
                        ProtocolType.TCP_DATA, "EASY", QuestionSupportStatus.SUPPORTED),
                new QuestionSummary(UUID.randomUUID(), secondVersion, 2, "JNP-2", "Second",
                        ProtocolType.UDP_DATA, "MEDIUM", QuestionSupportStatus.SUPPORTED)
        );

        assertThat(service.practices(userId, questions))
                .extracting(QuestionAccess::qCode)
                .containsExactly("ListA123", "ListB456");
    }
}
