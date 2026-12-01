package vn.edu.ptit.npoj.domain.question;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminQuestionRepository {
    List<AdminQuestionVersion> findVersions(String alias);

    Optional<AdminQuestionVersion> findVersion(String alias, int version);

    Optional<UUID> lockQuestionId(String alias);

    int nextVersion(UUID questionId);

    void insertDraft(
            UUID versionId,
            UUID questionId,
            int version,
            String checksum,
            String statementHtml,
            QuestionSupportStatus supportStatus,
            Instant now
    );

    void publish(UUID questionId, UUID versionId, Instant now);
}
