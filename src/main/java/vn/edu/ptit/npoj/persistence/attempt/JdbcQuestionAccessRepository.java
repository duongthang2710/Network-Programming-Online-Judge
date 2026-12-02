package vn.edu.ptit.npoj.persistence.attempt;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccess;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccessRepository;

@Repository
public class JdbcQuestionAccessRepository implements QuestionAccessRepository {
    private static final String SELECT = """
            SELECT qa.id, qa.user_id, qa.question_version_id, qa.scope_type, qa.scope_key,
                   qa.qcode, qa.qcode_hash, qa.valid_until, qa.created_at
            FROM question_access qa
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcQuestionAccessRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<QuestionAccess> find(UUID userId, UUID questionVersionId, String scopeKey) {
        return jdbcTemplate.query(SELECT + """
                WHERE qa.user_id = :userId AND qa.question_version_id = :questionVersionId
                  AND qa.scope_key = :scopeKey AND qa.revoked_at IS NULL
                """, Map.of("userId", userId, "questionVersionId", questionVersionId,
                        "scopeKey", scopeKey),
                rs -> rs.next() ? Optional.of(map(rs)) : Optional.empty());
    }

    @Override
    public QuestionAccess create(QuestionAccess access) {
        jdbcTemplate.update("""
                INSERT INTO question_access (
                    id, user_id, question_version_id, scope_type, scope_key,
                    qcode, qcode_hash, valid_until, created_at
                ) VALUES (
                    :id, :userId, :questionVersionId, :scopeType, :scopeKey,
                    :qCode, :qCodeHash, :validUntil, :createdAt
                )
                """, Map.ofEntries(
                Map.entry("id", access.id()),
                Map.entry("userId", access.userId()),
                Map.entry("questionVersionId", access.questionVersionId()),
                Map.entry("scopeType", access.scopeType()),
                Map.entry("scopeKey", access.scopeKey()),
                Map.entry("qCode", access.qCode()),
                Map.entry("qCodeHash", access.qCodeHash()),
                Map.entry("validUntil", access.validUntil() == null ? nullValue() : utc(access.validUntil())),
                Map.entry("createdAt", utc(access.createdAt()))
        ));
        return access;
    }

    @Override
    public Optional<QuestionAccess> findValidByCredentials(
            String studentCode, String qCodeHash, Instant now
    ) {
        return jdbcTemplate.query(SELECT + """
                JOIN app_user u ON u.id = qa.user_id
                LEFT JOIN exam_session_item esi ON esi.question_access_id = qa.id
                LEFT JOIN exam_session es ON es.id = esi.session_id
                WHERE u.student_code = :studentCode AND u.status = 'ACTIVE'
                  AND qa.qcode_hash = :qCodeHash AND qa.revoked_at IS NULL
                  AND (qa.valid_until IS NULL OR qa.valid_until > :now)
                  AND (qa.scope_type <> 'EXAM'
                       OR (es.state = 'ACTIVE' AND es.deadline_at > :now))
                """, Map.of("studentCode", studentCode, "qCodeHash", qCodeHash,
                        "now", utc(now)),
                rs -> rs.next() ? Optional.of(map(rs)) : Optional.empty());
    }

    private QuestionAccess map(ResultSet rs) throws SQLException {
        OffsetDateTime validUntil = rs.getObject("valid_until", OffsetDateTime.class);
        return new QuestionAccess(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("question_version_id", UUID.class),
                rs.getString("scope_type"),
                rs.getString("scope_key"),
                rs.getString("qcode"),
                rs.getString("qcode_hash"),
                validUntil == null ? null : validUntil.toInstant(),
                rs.getObject("created_at", OffsetDateTime.class).toInstant()
        );
    }

    private OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    private Object nullValue() {
        return new org.springframework.jdbc.core.SqlParameterValue(java.sql.Types.TIMESTAMP_WITH_TIMEZONE, null);
    }
}
