package vn.edu.ptit.npoj.application.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ImportedQuestion;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionImportRepository;
import vn.edu.ptit.npoj.domain.question.QuestionSource;

class QuestionImportServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");

    @Test
    void leavesCurrentVersionUnchangedWhenChecksumMatches() {
        var reader = mock(QuestionBankReader.class);
        var repository = mock(QuestionImportRepository.class);
        var source = source("same-checksum");
        var question = new ImportedQuestion(UUID.randomUUID(), source.sourceId(), 3, "same-checksum");
        Path path = Path.of("synthetic.json");
        when(reader.read(path)).thenReturn(List.of(source));
        when(repository.findBySourceId(source.sourceId())).thenReturn(Optional.of(question));

        var result = new QuestionImportService(
                reader,
                repository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        ).importFrom(path);

        assertThat(result).isEqualTo(new QuestionImportResult(1, 0, 0, 1));
        verify(repository).updateMetadata(question.id(), source, NOW);
        verify(repository, never()).insertVersion(question.id(), 4, source, NOW);
    }

    @Test
    void appendsVersionWhenChecksumChanges() {
        var reader = mock(QuestionBankReader.class);
        var repository = mock(QuestionImportRepository.class);
        var source = source("new-checksum");
        var question = new ImportedQuestion(UUID.randomUUID(), source.sourceId(), 3, "old-checksum");
        var versionId = UUID.randomUUID();
        Path path = Path.of("synthetic.json");
        when(reader.read(path)).thenReturn(List.of(source));
        when(repository.findBySourceId(source.sourceId())).thenReturn(Optional.of(question));
        when(repository.insertVersion(question.id(), 4, source, NOW)).thenReturn(versionId);

        var result = new QuestionImportService(
                reader,
                repository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        ).importFrom(path);

        assertThat(result).isEqualTo(new QuestionImportResult(1, 0, 1, 0));
        verify(repository).setCurrentVersion(question.id(), versionId, NOW);
    }

    private QuestionSource source(String checksum) {
        return new QuestionSource(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                1,
                "SYNTHETIC-1",
                "Synthetic question",
                "<p>Test-only statement</p>",
                ProtocolType.TCP_DATA,
                "EASY",
                "APPROVED",
                true,
                "{}",
                checksum
        );
    }
}
