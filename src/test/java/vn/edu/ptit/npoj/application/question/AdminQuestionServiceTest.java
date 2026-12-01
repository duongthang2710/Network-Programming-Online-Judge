package vn.edu.ptit.npoj.application.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.edu.ptit.npoj.domain.question.AdminQuestionRepository;
import vn.edu.ptit.npoj.domain.question.AdminQuestionVersion;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class AdminQuestionServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void createsImmutableDraftWithNextVersionAndContentChecksum() {
        var repository = mock(AdminQuestionRepository.class);
        UUID questionId = UUID.randomUUID();
        when(repository.lockQuestionId("JNP-700")).thenReturn(Optional.of(questionId));
        when(repository.nextVersion(questionId)).thenReturn(3);
        var expected = version(questionId, 3, false);
        when(repository.findVersion("JNP-700", 3)).thenReturn(Optional.of(expected));
        var service = new AdminQuestionService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.createDraft("jnp-700", "<p>Draft</p>", QuestionSupportStatus.SUPPORTED))
                .isSameAs(expected);

        var checksum = ArgumentCaptor.forClass(String.class);
        verify(repository).insertDraft(any(), eq(questionId), eq(3), checksum.capture(),
                eq("<p>Draft</p>"), eq(QuestionSupportStatus.SUPPORTED), eq(NOW));
        assertThat(checksum.getValue()).hasSize(64).matches("[0-9a-f]{64}");
    }

    @Test
    void publishesSelectedVersionAfterLockingQuestion() {
        var repository = mock(AdminQuestionRepository.class);
        UUID questionId = UUID.randomUUID();
        var selected = version(questionId, 2, false);
        var published = version(questionId, 2, true);
        when(repository.findVersion("JNP-700", 2)).thenReturn(Optional.of(selected), Optional.of(published));
        when(repository.lockQuestionId("JNP-700")).thenReturn(Optional.of(questionId));
        var service = new AdminQuestionService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(service.publish("JNP-700", 2)).isSameAs(published);
        verify(repository).publish(questionId, selected.versionId(), NOW);
    }

    private static AdminQuestionVersion version(UUID questionId, int version, boolean current) {
        return new AdminQuestionVersion(
                questionId, UUID.randomUUID(), version, "JNP-700", "TCP sum",
                ProtocolType.TCP_BYTE_RAW, "EASY", "<p>Draft</p>",
                QuestionSupportStatus.SUPPORTED, current ? NOW : null, NOW, current);
    }
}
