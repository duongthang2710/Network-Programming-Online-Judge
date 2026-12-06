package vn.edu.ptit.npoj.application.attempt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.question.QuestionCatalogService;
import vn.edu.ptit.npoj.config.AttemptProperties;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryPage;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.QuestionAttemptCommunication;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionDetail;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class AttemptServiceTest {

    @Test
    void startsAttemptWithoutPersistingPlainRuntimeCode() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(AttemptRepository.class);
        var creationService = mock(AttemptCreationService.class);
        var generator = mock(RuntimeQCodeGenerator.class);
        var hasher = new RuntimeQCodeHasher();
        var versionId = UUID.randomUUID();
        var userId = UUID.randomUUID();
        var now = Instant.parse("2026-11-30T10:00:00Z");
        when(catalog.getByAlias("JNP-1")).thenReturn(new QuestionDetail(
                UUID.randomUUID(), versionId, 1, 1, "JNP-1", "Synthetic", "<p>Test</p>",
                ProtocolType.TCP_DATA, "EASY", QuestionSupportStatus.UNASSESSED
        ));
        when(generator.generate()).thenReturn("Ab3dE7xY");
        when(generator.nextSeed()).thenReturn(42L);

        var service = new AttemptService(
                catalog,
                repository,
                creationService,
                generator,
                hasher,
                new AttemptProperties(Duration.ofMinutes(10), Duration.ofSeconds(30)),
                Clock.fixed(now, ZoneOffset.UTC)
        );
        var result = service.start(userId, "JNP-1");

        assertThat(result.runtimeQCode()).isEqualTo("Ab3dE7xY");
        assertThat(result.attempt().runtimeQCodeHash()).isEqualTo(hasher.hash("Ab3dE7xY"));
        assertThat(result.attempt().runtimeQCodeHash()).doesNotContain("Ab3dE7xY");
        assertThat(result.attempt().state()).isEqualTo(AttemptState.TOKEN_ISSUED);
        assertThat(result.attempt().deadlineAt()).isEqualTo(now.plus(Duration.ofMinutes(10)));
        verify(creationService).createWithEvent(result.attempt(), now);
    }

    @Test
    void delegatesHistoryPaginationWithinCurrentUserScope() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(AttemptRepository.class);
        var creationService = mock(AttemptCreationService.class);
        var generator = mock(RuntimeQCodeGenerator.class);
        var userId = UUID.randomUUID();
        var expected = new AttemptHistoryPage(java.util.List.of(), 2, 10, 0);
        when(repository.findHistoryByUserId(userId, 2, 10)).thenReturn(expected);
        var service = new AttemptService(
                catalog, repository, creationService, generator, new RuntimeQCodeHasher(),
                new AttemptProperties(Duration.ofMinutes(10), Duration.ofSeconds(30)),
                Clock.systemUTC());

        assertThat(service.history(userId, 2, 10)).isSameAs(expected);
        verify(repository).findHistoryByUserId(userId, 2, 10);
    }

    @Test
    void delegatesQuestionCommunicationsWithinCurrentUserScope() {
        var catalog = mock(QuestionCatalogService.class);
        var repository = mock(AttemptRepository.class);
        var userId = UUID.randomUUID();
        var communication = new QuestionAttemptCommunication(
                UUID.randomUUID(), vn.edu.ptit.npoj.domain.attempt.Verdict.ACCEPTED,
                "ptit.edu, example.com", "ptit.edu", "ptit.edu",
                Instant.EPOCH, Instant.EPOCH.plusSeconds(1)
        );
        when(repository.findPracticeCommunications(userId, "JNP-600", 20))
                .thenReturn(java.util.List.of(communication));
        when(catalog.getByAlias("JNP-600")).thenReturn(mock(QuestionDetail.class));
        var service = new AttemptService(
                catalog, repository, mock(AttemptCreationService.class),
                mock(RuntimeQCodeGenerator.class), new RuntimeQCodeHasher(),
                new AttemptProperties(Duration.ofMinutes(10), Duration.ofSeconds(30)),
                Clock.systemUTC());

        assertThat(service.practiceCommunications(userId, "JNP-600", 20))
                .containsExactly(communication);
        verify(repository).findPracticeCommunications(userId, "JNP-600", 20);
    }

    @Test
    void delegatesAcceptedPracticeAliasesWithinCurrentUserScope() {
        var repository = mock(AttemptRepository.class);
        var userId = UUID.randomUUID();
        var aliases = List.of("JNP-600", "JNP-601");
        when(repository.findAcceptedPracticeQuestionAliases(userId, aliases))
                .thenReturn(Set.of("JNP-600"));
        var service = new AttemptService(
                mock(QuestionCatalogService.class), repository,
                mock(AttemptCreationService.class), mock(RuntimeQCodeGenerator.class),
                new RuntimeQCodeHasher(),
                new AttemptProperties(Duration.ofMinutes(10), Duration.ofSeconds(30)),
                Clock.systemUTC());

        assertThat(service.acceptedPracticeQuestionAliases(userId, aliases))
                .containsExactly("JNP-600");
        verify(repository).findAcceptedPracticeQuestionAliases(userId, aliases);
    }

    @Test
    void delegatesAttemptedPracticeAliasesWithinCurrentUserScope() {
        var repository = mock(AttemptRepository.class);
        var userId = UUID.randomUUID();
        var aliases = List.of("JNP-600", "JNP-601");
        when(repository.findAttemptedPracticeQuestionAliases(userId, aliases))
                .thenReturn(Set.of("JNP-601"));
        var service = new AttemptService(
                mock(QuestionCatalogService.class), repository,
                mock(AttemptCreationService.class), mock(RuntimeQCodeGenerator.class),
                new RuntimeQCodeHasher(),
                new AttemptProperties(Duration.ofMinutes(10), Duration.ofSeconds(30)),
                Clock.systemUTC());

        assertThat(service.attemptedPracticeQuestionAliases(userId, aliases))
                .containsExactly("JNP-601");
        verify(repository).findAttemptedPracticeQuestionAliases(userId, aliases);
    }
}
