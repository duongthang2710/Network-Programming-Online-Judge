package vn.edu.ptit.npoj.application.question;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.question.QuestionImportRepository;

@Service
public class QuestionImportService {

    private final QuestionBankReader reader;
    private final QuestionImportRepository repository;
    private final Clock clock;

    public QuestionImportService(
            QuestionBankReader reader,
            QuestionImportRepository repository,
            Clock clock
    ) {
        this.reader = reader;
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public QuestionImportResult importFrom(Path path) {
        var sources = reader.read(path);
        int created = 0;
        int updated = 0;
        int unchanged = 0;
        Instant now = clock.instant();

        for (var source : sources) {
            var existing = repository.findBySourceId(source.sourceId());
            if (existing.isEmpty()) {
                var questionId = repository.insertQuestion(source, now);
                var versionId = repository.insertVersion(questionId, 1, source, now);
                repository.setCurrentVersion(questionId, versionId, now);
                created++;
                continue;
            }

            var question = existing.orElseThrow();
            repository.updateMetadata(question.id(), source, now);
            if (source.checksum().equals(question.currentChecksum())) {
                unchanged++;
                continue;
            }

            var versionId = repository.insertVersion(
                    question.id(), question.currentVersion() + 1, source, now
            );
            repository.setCurrentVersion(question.id(), versionId, now);
            updated++;
        }

        return new QuestionImportResult(sources.size(), created, updated, unchanged);
    }
}
