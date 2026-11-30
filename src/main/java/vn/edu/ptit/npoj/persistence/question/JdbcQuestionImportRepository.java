package vn.edu.ptit.npoj.persistence.question;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.question.ImportedQuestion;
import vn.edu.ptit.npoj.domain.question.QuestionImportRepository;
import vn.edu.ptit.npoj.domain.question.QuestionSource;

@Repository
public class JdbcQuestionImportRepository implements QuestionImportRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcQuestionImportRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<ImportedQuestion> findBySourceId(UUID sourceId) {
        return jdbcTemplate.query(
                """
                SELECT q.id, q.source_id, COALESCE(qv.version, 0) AS current_version,
                       qv.source_checksum AS current_checksum
                FROM question q
                LEFT JOIN question_version qv ON qv.id = q.current_version_id
                WHERE q.source_id = :sourceId
                """,
                Map.of("sourceId", sourceId),
                resultSet -> resultSet.next() ? Optional.of(mapImported(resultSet)) : Optional.empty()
        );
    }

    @Override
    public UUID insertQuestion(QuestionSource source, Instant now) {
        UUID id = UUID.randomUUID();
        var parameters = commonParameters(source, now);
        parameters.put("id", id);
        jdbcTemplate.update(
                """
                INSERT INTO question (
                    id, source_id, source_code, alias, title, protocol_type, level,
                    source_status, is_public, created_at, updated_at
                ) VALUES (
                    :id, :sourceId, :sourceCode, :alias, :title, :protocolType, :level,
                    :sourceStatus, :isPublic, :now, :now
                )
                """,
                parameters
        );
        return id;
    }

    @Override
    public void updateMetadata(UUID questionId, QuestionSource source, Instant now) {
        var parameters = commonParameters(source, now);
        parameters.put("questionId", questionId);
        jdbcTemplate.update(
                """
                UPDATE question SET
                    source_code = :sourceCode,
                    alias = :alias,
                    title = :title,
                    protocol_type = :protocolType,
                    level = :level,
                    source_status = :sourceStatus,
                    is_public = :isPublic,
                    updated_at = :now
                WHERE id = :questionId
                """,
                parameters
        );
    }

    @Override
    public UUID insertVersion(UUID questionId, int version, QuestionSource source, Instant now) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                INSERT INTO question_version (
                    id, question_id, version, source_checksum, statement_html, manifest_json,
                    support_status, published_at, created_at
                ) VALUES (
                    :id, :questionId, :version, :checksum, :statementHtml,
                    CAST(:manifestJson AS JSONB), :supportStatus, :publishedAt, :createdAt
                )
                """,
                Map.of(
                        "id", id,
                        "questionId", questionId,
                        "version", version,
                        "checksum", source.checksum(),
                        "statementHtml", source.statementHtml(),
                        "manifestJson", source.manifestJson(),
                        "supportStatus", "UNASSESSED",
                        "publishedAt", utc(now),
                        "createdAt", utc(now)
                )
        );
        return id;
    }

    @Override
    public void setCurrentVersion(UUID questionId, UUID versionId, Instant now) {
        jdbcTemplate.update(
                """
                UPDATE question
                SET current_version_id = :versionId, updated_at = :now
                WHERE id = :questionId
                """,
                Map.of("versionId", versionId, "now", utc(now), "questionId", questionId)
        );
    }

    private ImportedQuestion mapImported(ResultSet resultSet) throws SQLException {
        return new ImportedQuestion(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("source_id", UUID.class),
                resultSet.getInt("current_version"),
                resultSet.getString("current_checksum")
        );
    }

    private Map<String, Object> commonParameters(QuestionSource source, Instant now) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("sourceId", source.sourceId());
        parameters.put("sourceCode", source.sourceCode());
        parameters.put("alias", source.alias());
        parameters.put("title", source.title());
        parameters.put("protocolType", source.protocolType().name());
        parameters.put("level", source.level());
        parameters.put("sourceStatus", source.sourceStatus());
        parameters.put("isPublic", source.publicQuestion());
        parameters.put("now", utc(now));
        return parameters;
    }

    private OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
