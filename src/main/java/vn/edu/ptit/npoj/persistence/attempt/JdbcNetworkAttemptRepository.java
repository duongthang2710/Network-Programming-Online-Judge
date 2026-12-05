package vn.edu.ptit.npoj.persistence.attempt;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptSnapshot;
import vn.edu.ptit.npoj.domain.attempt.QuestionRuntimeDescriptor;
import vn.edu.ptit.npoj.domain.attempt.ReusableNetworkChallenge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Repository
public class JdbcNetworkAttemptRepository implements NetworkAttemptRepository {

    private static final String AWAITING_SELECT = """
            SELECT a.id, q.alias, q.protocol_type, a.expected_json ->> 'answer' AS expected_answer,
                   a.deadline_at, a.version
            FROM attempt a
            JOIN question_version qv ON qv.id = a.question_version_id
            JOIN question q ON q.id = qv.question_id
            WHERE a.state = 'AWAITING_ANSWER'
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcNetworkAttemptRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<QuestionRuntimeDescriptor> findQuestion(UUID questionVersionId) {
        return jdbcTemplate.query(
                """
                SELECT qv.id AS question_version_id, q.alias, q.protocol_type
                FROM question_version qv
                JOIN question q ON q.id = qv.question_id
                WHERE qv.id = :questionVersionId
                """,
                Map.of("questionVersionId", questionVersionId),
                resultSet -> resultSet.next()
                        ? Optional.of(new QuestionRuntimeDescriptor(
                                resultSet.getObject("question_version_id", UUID.class),
                                resultSet.getString("alias"),
                                ProtocolType.valueOf(resultSet.getString("protocol_type"))))
                        : Optional.empty()
        );
    }

    @Override
    public Optional<ReusableNetworkChallenge> findReusableChallenge(
            String studentCode,
            String qCodeHash,
            ProtocolType protocolType,
            java.time.Instant now
    ) {
        return jdbcTemplate.query(
                """
                SELECT a.id, a.transport_request_id, a.input_json ->> 'payload' AS payload,
                       q.protocol_type, q.alias
                FROM attempt a
                JOIN app_user u ON u.id = a.user_id
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE u.student_code = :studentCode
                  AND a.runtime_qcode_hash = :qCodeHash
                  AND q.protocol_type = :protocolType
                  AND a.state = 'AWAITING_ANSWER'
                  AND a.deadline_at > :now
                """,
                Map.of(
                        "studentCode", studentCode,
                        "qCodeHash", qCodeHash,
                        "protocolType", protocolType.name(),
                        "now", utc(now)
                ),
                resultSet -> resultSet.next()
                        ? Optional.of(new ReusableNetworkChallenge(
                                resultSet.getObject("id", UUID.class),
                                resultSet.getString("transport_request_id"),
                                resultSet.getString("payload"),
                                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                                resultSet.getString("alias")))
                        : Optional.empty()
        );
    }

    @Override
    public Optional<ReusableNetworkChallenge> findReusableChallengeAny(
            String studentCode, String qCodeHash, Set<ProtocolType> protocolTypes,
            java.time.Instant now
    ) {
        return jdbcTemplate.query(
                """
                SELECT a.id, a.transport_request_id, a.input_json ->> 'payload' AS payload,
                       q.protocol_type, q.alias
                FROM attempt a
                JOIN app_user u ON u.id = a.user_id
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE u.student_code = :studentCode
                  AND a.runtime_qcode_hash = :qCodeHash
                  AND q.protocol_type IN (:protocolTypes)
                  AND a.state = 'AWAITING_ANSWER'
                  AND a.deadline_at > :now
                """,
                Map.of("studentCode", studentCode, "qCodeHash", qCodeHash,
                        "protocolTypes", protocolTypes.stream().map(Enum::name).toList(),
                        "now", utc(now)),
                resultSet -> resultSet.next() ? Optional.of(new ReusableNetworkChallenge(
                        resultSet.getObject("id", UUID.class),
                        resultSet.getString("transport_request_id"),
                        resultSet.getString("payload"),
                        ProtocolType.valueOf(resultSet.getString("protocol_type")),
                        resultSet.getString("alias"))) : Optional.empty()
        );
    }

    @Override
    public Optional<ReusableNetworkChallenge> findReusableChallengeByRequestId(
            String requestId, ProtocolType protocolType, java.time.Instant now
    ) {
        return jdbcTemplate.query(
                """
                SELECT a.id, a.transport_request_id, a.input_json ->> 'payload' AS payload,
                       q.protocol_type, q.alias
                FROM attempt a
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE a.transport_request_id = :requestId
                  AND q.protocol_type = :protocolType
                  AND a.state = 'AWAITING_ANSWER'
                  AND a.deadline_at > :now
                """,
                Map.of("requestId", requestId, "protocolType", protocolType.name(), "now", utc(now)),
                resultSet -> resultSet.next() ? Optional.of(new ReusableNetworkChallenge(
                        resultSet.getObject("id", UUID.class), resultSet.getString("transport_request_id"),
                        resultSet.getString("payload"), ProtocolType.valueOf(resultSet.getString("protocol_type")),
                        resultSet.getString("alias")))
                        : Optional.empty()
        );
    }

    @Override
    public boolean storeChallenge(
            UUID attemptId,
            int expectedVersion,
            String requestId,
            GeneratedChallenge challenge,
            java.time.Instant occurredAt
    ) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("attemptId", attemptId);
        parameters.put("expectedVersion", expectedVersion);
        parameters.put("requestId", requestId);
        parameters.put("payload", challenge.payload());
        parameters.put("expectedAnswer", challenge.expectedAnswer());
        parameters.put("occurredAt", utc(occurredAt));
        return jdbcTemplate.update(
                """
                UPDATE attempt
                SET state = 'AWAITING_ANSWER',
                    transport_request_id = :requestId,
                    input_json = jsonb_build_object('payload', CAST(:payload AS TEXT)),
                    expected_json = jsonb_build_object('answer', CAST(:expectedAnswer AS TEXT)),
                    version = version + 1
                WHERE id = :attemptId
                  AND state = 'CLIENT_IDENTIFIED'
                  AND version = :expectedVersion
                """,
                parameters
        ) == 1;
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingById(UUID attemptId) {
        return queryOne(
                AWAITING_SELECT + " AND a.id = :attemptId",
                Map.of("attemptId", attemptId)
        );
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingByRequestId(String requestId) {
        return queryOne(
                AWAITING_SELECT + " AND a.transport_request_id = :requestId",
                Map.of("requestId", requestId)
        );
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingByCredentials(
            String studentCode, String qCodeHash, ProtocolType protocolType
    ) {
        return findAwaitingByCredentialsAny(studentCode, qCodeHash, Set.of(protocolType));
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingByCredentialsAny(
            String studentCode, String qCodeHash, Set<ProtocolType> protocolTypes
    ) {
        return queryOne(
                """
                SELECT a.id, q.alias, q.protocol_type,
                       a.expected_json ->> 'answer' AS expected_answer,
                       a.deadline_at, a.version
                FROM attempt a
                JOIN app_user u ON u.id = a.user_id
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE a.state = 'AWAITING_ANSWER'
                   AND u.student_code = :studentCode
                   AND a.runtime_qcode_hash = :qCodeHash
                   AND q.protocol_type IN (:protocolTypes)
                ORDER BY a.started_at DESC
                LIMIT 1
                """,
                Map.of("studentCode", studentCode, "qCodeHash", qCodeHash,
                        "protocolTypes", protocolTypes.stream().map(Enum::name).toList())
        );
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingByCorrelation(
            String studentCode, String qCodeHash, String requestId, ProtocolType protocolType
    ) {
        return queryOne(
                """
                SELECT a.id, q.alias, q.protocol_type,
                       a.expected_json ->> 'answer' AS expected_answer,
                       a.deadline_at, a.version
                FROM attempt a
                JOIN app_user u ON u.id = a.user_id
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE a.state = 'AWAITING_ANSWER'
                  AND u.student_code = :studentCode
                  AND a.runtime_qcode_hash = :qCodeHash
                  AND a.transport_request_id = :requestId
                  AND q.protocol_type = :protocolType
                """,
                Map.of("studentCode", studentCode, "qCodeHash", qCodeHash,
                        "requestId", requestId, "protocolType", protocolType.name())
        );
    }

    @Override
    public Optional<NetworkAttemptSnapshot> findAwaitingByCorrelationAny(
            String studentCode, String qCodeHash, String requestId,
            Set<ProtocolType> protocolTypes
    ) {
        return queryOne(
                """
                SELECT a.id, q.alias, q.protocol_type,
                       a.expected_json ->> 'answer' AS expected_answer,
                       a.deadline_at, a.version
                FROM attempt a
                JOIN app_user u ON u.id = a.user_id
                JOIN question_version qv ON qv.id = a.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE a.state = 'AWAITING_ANSWER'
                  AND u.student_code = :studentCode
                  AND a.runtime_qcode_hash = :qCodeHash
                  AND a.transport_request_id = :requestId
                  AND q.protocol_type IN (:protocolTypes)
                """,
                Map.of("studentCode", studentCode, "qCodeHash", qCodeHash,
                        "requestId", requestId,
                        "protocolTypes", protocolTypes.stream().map(Enum::name).toList())
        );
    }

    @Override
    public boolean close(
            UUID attemptId,
            int expectedVersion,
            String submittedAnswer,
            Verdict verdict,
            String errorCode,
            java.time.Instant finishedAt
    ) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("attemptId", attemptId);
        parameters.put("expectedVersion", expectedVersion);
        parameters.put("submittedAnswer", submittedAnswer);
        parameters.put("verdict", verdict.name());
        parameters.put("errorCode", errorCode);
        parameters.put("finishedAt", utc(finishedAt));
        return jdbcTemplate.update(
                """
                UPDATE attempt
                SET state = 'CLOSED', verdict = :verdict, error_code = :errorCode,
                    submitted_json = CASE
                        WHEN :submittedAnswer IS NULL THEN NULL
                        ELSE jsonb_build_object('answer', CAST(:submittedAnswer AS TEXT))
                    END,
                    finished_at = :finishedAt, version = version + 1
                WHERE id = :attemptId
                  AND state = 'AWAITING_ANSWER'
                  AND version = :expectedVersion
                """,
                parameters
        ) == 1;
    }

    private Optional<NetworkAttemptSnapshot> queryOne(
            String sql,
            Map<String, ?> parameters
    ) {
        return jdbcTemplate.query(
                sql,
                parameters,
                resultSet -> resultSet.next() ? Optional.of(mapSnapshot(resultSet)) : Optional.empty()
        );
    }

    private NetworkAttemptSnapshot mapSnapshot(ResultSet resultSet) throws SQLException {
        return new NetworkAttemptSnapshot(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("alias"),
                ProtocolType.valueOf(resultSet.getString("protocol_type")),
                resultSet.getString("expected_answer"),
                resultSet.getObject("deadline_at", OffsetDateTime.class).toInstant(),
                resultSet.getInt("version")
        );
    }

    private OffsetDateTime utc(java.time.Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
