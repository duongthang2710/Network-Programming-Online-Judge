package vn.edu.ptit.npoj.domain.question;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface QuestionImportRepository {

    Optional<ImportedQuestion> findBySourceId(UUID sourceId);

    UUID insertQuestion(QuestionSource source, Instant now);

    void updateMetadata(UUID questionId, QuestionSource source, Instant now);

    UUID insertVersion(UUID questionId, int version, QuestionSource source, Instant now);

    void setCurrentVersion(UUID questionId, UUID versionId, Instant now);
}
