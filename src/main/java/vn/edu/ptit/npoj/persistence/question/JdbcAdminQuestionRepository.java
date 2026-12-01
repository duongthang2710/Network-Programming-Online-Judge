package vn.edu.ptit.npoj.persistence.question;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.question.AdminQuestionRepository;
import vn.edu.ptit.npoj.domain.question.AdminQuestionVersion;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Repository
public class JdbcAdminQuestionRepository implements AdminQuestionRepository {
    private static final String VERSION_SELECT = """
            SELECT q.id AS question_id, qv.id AS version_id, qv.version, q.alias, q.title,
                   q.protocol_type, q.level, qv.statement_html, qv.support_status,
                   qv.published_at, qv.created_at,
                   CASE WHEN q.current_version_id = qv.id THEN TRUE ELSE FALSE END AS is_current
            FROM question q
            JOIN question_version qv ON qv.question_id = q.id
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcAdminQuestionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<AdminQuestionVersion> findVersions(String alias) {
        return jdbcTemplate.query(
                VERSION_SELECT + " WHERE q.alias = :alias ORDER BY qv.version DESC",
                Map.of("alias", alias),
                (resultSet, rowNumber) -> map(resultSet));
    }

    @Override
    public Optional<AdminQuestionVersion> findVersion(String alias, int version) {
        return jdbcTemplate.query(
                VERSION_SELECT + " WHERE q.alias = :alias AND qv.version = :version",
                Map.of("alias", alias, "version", version),
                resultSet -> resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty());
    }

    @Override
    public Optional<UUID> lockQuestionId(String alias) {
        return jdbcTemplate.query(
                "SELECT id FROM question WHERE alias = :alias FOR UPDATE",
                Map.of("alias", alias),
                resultSet -> resultSet.next()
                        ? Optional.of(resultSet.getObject("id", UUID.class)) : Optional.empty());
    }

    @Override
    public int nextVersion(UUID questionId) {
        Integer value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(version), 0) + 1 FROM question_version WHERE question_id = :questionId",
                Map.of("questionId", questionId), Integer.class);
        return value == null ? 1 : value;
    }

    @Override
    public void insertDraft(
            UUID versionId, UUID questionId, int version, String checksum,
            String statementHtml, QuestionSupportStatus supportStatus, Instant now
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO question_version (
                    id, question_id, version, source_checksum, statement_html,
                    manifest_json, support_status, published_at, created_at
                ) VALUES (
                    :id, :questionId, :version, :checksum, :statementHtml,
                    CAST('{}' AS JSONB), :supportStatus, NULL, :createdAt
                )
                """,
                Map.of(
                        "id", versionId,
                        "questionId", questionId,
                        "version", version,
                        "checksum", checksum,
                        "statementHtml", statementHtml,
                        "supportStatus", supportStatus.name(),
                        "createdAt", utc(now)));
    }

    @Override
    public void publish(UUID questionId, UUID versionId, Instant now) {
        jdbcTemplate.update(
                "UPDATE question_version SET published_at = :now WHERE id = :versionId",
                Map.of("now", utc(now), "versionId", versionId));
        jdbcTemplate.update(
                "UPDATE question SET current_version_id = :versionId, updated_at = :now WHERE id = :questionId",
                Map.of("versionId", versionId, "now", utc(now), "questionId", questionId));
    }

    private AdminQuestionVersion map(ResultSet resultSet) throws SQLException {
        OffsetDateTime publishedAt = resultSet.getObject("published_at", OffsetDateTime.class);
        return new AdminQuestionVersion(
                resultSet.getObject("question_id", UUID.class),
                resultSet.getObject("version_id", UUID.class),
                resultSet.getInt("version"),
                resultSet.getString("alias"),
                resultSet.getString("title"),
                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                resultSet.getString("level"),
                resultSet.getString("statement_html"),
                QuestionSupportStatus.valueOf(resultSet.getString("support_status")),
                publishedAt == null ? null : publishedAt.toInstant(),
                resultSet.getObject("created_at", OffsetDateTime.class).toInstant(),
                resultSet.getBoolean("is_current"));
    }

    private OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
