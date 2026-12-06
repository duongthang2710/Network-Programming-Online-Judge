package vn.edu.ptit.npoj.persistence.attempt;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryItem;
import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryPage;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.QuestionAttemptCommunication;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Repository
public class JdbcAttemptRepository implements AttemptRepository {

    private static final String SELECT_COLUMNS = """
            SELECT id, user_id, question_version_id, runtime_qcode_hash, state, verdict,
                   seed, reference_time, started_at, deadline_at, finished_at, version
            FROM attempt
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcAttemptRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Attempt create(Attempt attempt) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("id", attempt.id());
        parameters.put("userId", attempt.userId());
        parameters.put("questionVersionId", attempt.questionVersionId());
        parameters.put("qCodeHash", attempt.runtimeQCodeHash());
        parameters.put("state", attempt.state().name());
        parameters.put("seed", attempt.seed());
        parameters.put("referenceTime", utc(attempt.referenceTime()));
        parameters.put("startedAt", utc(attempt.startedAt()));
        parameters.put("deadlineAt", utc(attempt.deadlineAt()));
        parameters.put("version", attempt.version());
        jdbcTemplate.update(
                """
                INSERT INTO attempt (
                    id, user_id, question_version_id, runtime_qcode_hash, state, seed,
                    reference_time, started_at, deadline_at, version
                ) VALUES (
                    :id, :userId, :questionVersionId, :qCodeHash, :state, :seed,
                    :referenceTime, :startedAt, :deadlineAt, :version
                )
                """,
                parameters
        );
        return attempt;
    }

    @Override
    public void appendEvent(
            UUID attemptId,
            String stage,
            String eventType,
            java.time.Instant occurredAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO attempt_event (
                    attempt_id, stage, event_type, safe_metadata_json, occurred_at
                ) VALUES (
                    :attemptId, :stage, :eventType, CAST('{}' AS JSONB), :occurredAt
                )
                """,
                Map.of(
                        "attemptId", attemptId,
                        "stage", stage,
                        "eventType", eventType,
                        "occurredAt", utc(occurredAt)
                )
        );
    }

    @Override
    public Optional<Attempt> findByIdAndUserId(UUID attemptId, UUID userId) {
        return jdbcTemplate.query(
                SELECT_COLUMNS + " WHERE id = :attemptId AND user_id = :userId",
                Map.of("attemptId", attemptId, "userId", userId),
                resultSet -> resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty()
        );
    }

    @Override
    public AttemptHistoryPage findHistoryByUserId(UUID userId, int page, int size) {
        Map<String, Object> parameters = Map.of(
                "userId", userId,
                "limit", size,
                "offset", (long) page * size
        );
        List<AttemptHistoryItem> content = jdbcTemplate.query(
                """
                SELECT a.id, q.alias, q.title, q.protocol_type, a.state, a.verdict,
                       a.started_at, a.deadline_at, a.finished_at
                FROM attempt a
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE a.user_id = :userId
                ORDER BY a.started_at DESC, a.id DESC
                LIMIT :limit OFFSET :offset
                """,
                parameters,
                (resultSet, rowNumber) -> historyItem(resultSet)
        );
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM attempt WHERE user_id = :userId",
                Map.of("userId", userId),
                Long.class
        );
        return new AttemptHistoryPage(content, page, size, total == null ? 0 : total);
    }

    @Override
    public List<QuestionAttemptCommunication> findPracticeCommunications(
            UUID userId,
            String questionAlias,
            int limit
    ) {
        return jdbcTemplate.query(
                """
                SELECT a.id, a.verdict,
                       a.input_json ->> 'payload' AS input,
                       a.expected_json ->> 'answer' AS expected,
                       a.submitted_json ->> 'answer' AS submitted,
                       a.started_at, a.finished_at
                FROM attempt a
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                JOIN question_access qa
                  ON qa.user_id = a.user_id
                 AND qa.question_version_id = a.question_version_id
                 AND qa.qcode_hash = a.runtime_qcode_hash
                 AND qa.scope_type = 'PRACTICE'
                WHERE a.user_id = :userId
                  AND q.alias = :questionAlias
                  AND a.state = 'CLOSED'
                ORDER BY a.finished_at DESC, a.id DESC
                LIMIT :limit
                """,
                Map.of(
                        "userId", userId,
                        "questionAlias", questionAlias,
                        "limit", limit
                ),
                (resultSet, rowNumber) -> new QuestionAttemptCommunication(
                        resultSet.getObject("id", UUID.class),
                        Verdict.valueOf(resultSet.getString("verdict")),
                        resultSet.getString("input"),
                        resultSet.getString("expected"),
                        resultSet.getString("submitted"),
                        resultSet.getObject("started_at", OffsetDateTime.class).toInstant(),
                        resultSet.getObject("finished_at", OffsetDateTime.class).toInstant()
                )
        );
    }

    @Override
    public Set<String> findAcceptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    ) {
        return new HashSet<>(jdbcTemplate.query(
                """
                SELECT DISTINCT q.alias
                FROM attempt a
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                JOIN question_access qa
                  ON qa.user_id = a.user_id
                 AND qa.question_version_id = a.question_version_id
                 AND qa.qcode_hash = a.runtime_qcode_hash
                 AND qa.scope_type = 'PRACTICE'
                WHERE a.user_id = :userId
                  AND q.alias IN (:questionAliases)
                  AND a.state = 'CLOSED'
                  AND a.verdict = 'ACCEPTED'
                """,
                Map.of("userId", userId, "questionAliases", questionAliases),
                (resultSet, rowNumber) -> resultSet.getString("alias")
        ));
    }

    @Override
    public Set<String> findAttemptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    ) {
        return new HashSet<>(jdbcTemplate.query(
                """
                SELECT DISTINCT q.alias
                FROM attempt a
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                JOIN question_access qa
                  ON qa.user_id = a.user_id
                 AND qa.question_version_id = a.question_version_id
                 AND qa.qcode_hash = a.runtime_qcode_hash
                 AND qa.scope_type = 'PRACTICE'
                WHERE a.user_id = :userId
                  AND q.alias IN (:questionAliases)
                  AND a.state = 'CLOSED'
                  AND a.verdict IS NOT NULL
                """,
                Map.of("userId", userId, "questionAliases", questionAliases),
                (resultSet, rowNumber) -> resultSet.getString("alias")
        ));
    }

    @Override
    public Optional<Attempt> claimByStudentCodeAndQCodeHash(
            String studentCode,
            String qCodeHash,
            java.time.Instant now
    ) {
        return jdbcTemplate.query(
                """
                UPDATE attempt a
                SET state = 'CLIENT_IDENTIFIED', version = a.version + 1
                FROM app_user u
                WHERE a.user_id = u.id
                  AND u.student_code = :studentCode
                  AND a.runtime_qcode_hash = :qCodeHash
                  AND a.state = 'TOKEN_ISSUED'
                  AND a.deadline_at > :now
                RETURNING a.id, a.user_id, a.question_version_id, a.runtime_qcode_hash,
                          a.state, a.verdict, a.seed, a.reference_time, a.started_at,
                          a.deadline_at, a.finished_at, a.version
                """,
                Map.of(
                        "studentCode", studentCode,
                        "qCodeHash", qCodeHash,
                        "now", utc(now)
                ),
                resultSet -> resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty()
        );
    }

    @Override
    public List<UUID> expireOverdue(java.time.Instant now) {
        return jdbcTemplate.query(
                """
                UPDATE attempt
                SET state = 'CLOSED', verdict = 'TIMEOUT', finished_at = :now,
                    version = version + 1
                WHERE state <> 'CLOSED' AND deadline_at <= :now
                RETURNING id
                """,
                Map.of("now", utc(now)),
                (resultSet, rowNumber) -> resultSet.getObject("id", UUID.class)
        );
    }

    private Attempt map(ResultSet resultSet) throws SQLException {
        String verdict = resultSet.getString("verdict");
        OffsetDateTime finishedAt = resultSet.getObject("finished_at", OffsetDateTime.class);
        return new Attempt(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                resultSet.getObject("question_version_id", UUID.class),
                resultSet.getString("runtime_qcode_hash"),
                AttemptState.valueOf(resultSet.getString("state")),
                verdict == null ? null : Verdict.valueOf(verdict),
                resultSet.getLong("seed"),
                resultSet.getObject("reference_time", OffsetDateTime.class).toInstant(),
                resultSet.getObject("started_at", OffsetDateTime.class).toInstant(),
                resultSet.getObject("deadline_at", OffsetDateTime.class).toInstant(),
                finishedAt == null ? null : finishedAt.toInstant(),
                resultSet.getInt("version")
        );
    }

    private AttemptHistoryItem historyItem(ResultSet resultSet) throws SQLException {
        String verdict = resultSet.getString("verdict");
        OffsetDateTime finishedAt = resultSet.getObject("finished_at", OffsetDateTime.class);
        return new AttemptHistoryItem(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("alias"),
                resultSet.getString("title"),
                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                AttemptState.valueOf(resultSet.getString("state")),
                verdict == null ? null : Verdict.valueOf(verdict),
                resultSet.getObject("started_at", OffsetDateTime.class).toInstant(),
                resultSet.getObject("deadline_at", OffsetDateTime.class).toInstant(),
                finishedAt == null ? null : finishedAt.toInstant()
        );
    }

    private OffsetDateTime utc(java.time.Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
