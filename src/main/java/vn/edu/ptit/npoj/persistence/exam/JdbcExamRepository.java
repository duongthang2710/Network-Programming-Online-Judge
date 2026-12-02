package vn.edu.ptit.npoj.persistence.exam;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.exam.ExamRepository;
import vn.edu.ptit.npoj.domain.exam.ExamAccessTarget;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamSessionItem;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;
import vn.edu.ptit.npoj.domain.exam.ExamTemplateRandomSlot;
import vn.edu.ptit.npoj.domain.exam.ExamSessionQuestionSelection;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Repository
public class JdbcExamRepository implements ExamRepository {
    private static final String TEMPLATE_SELECT = """
            SELECT et.id, et.code, et.title, et.duration_seconds, et.review_policy,
                   COUNT(template_item.position) AS question_count,
                   COALESCE(SUM(template_item.points), 0) AS total_points
            FROM exam_template et
            LEFT JOIN LATERAL (
                SELECT etq.position, etq.points
                FROM exam_template_question etq
                WHERE etq.template_id = et.id
                UNION ALL
                SELECT ers.position, ers.points
                FROM exam_template_random_slot ers
                WHERE ers.template_id = et.id
            ) template_item ON TRUE
            """;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcExamRepository(NamedParameterJdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @Override public List<ExamTemplate> findActiveTemplates() {
        return jdbcTemplate.query(TEMPLATE_SELECT + " WHERE et.active = TRUE GROUP BY et.id ORDER BY et.created_at DESC",
                Map.of(), (rs, row) -> template(rs));
    }

    @Override public Optional<ExamTemplate> findActiveTemplate(UUID templateId) {
        return jdbcTemplate.query(TEMPLATE_SELECT + " WHERE et.active = TRUE AND et.id = :id GROUP BY et.id",
                Map.of("id", templateId), rs -> rs.next() ? Optional.of(template(rs)) : Optional.empty());
    }

    @Override public List<String> findTemplateQuestionAliases(UUID templateId) {
        return jdbcTemplate.queryForList("""
                SELECT q.alias
                FROM exam_template_question etq
                JOIN question_version qv ON qv.id = etq.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE etq.template_id = :templateId
                ORDER BY etq.position
                """, Map.of("templateId", templateId), String.class);
    }

    @Override public UUID createTemplate(String code, String title, int durationSeconds, String policy, Instant now) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO exam_template (id, code, title, duration_seconds, review_policy, active, created_at, updated_at)
                VALUES (:id, :code, :title, :duration, :policy, TRUE, :now, :now)
                """, Map.of("id", id, "code", code, "title", title, "duration", durationSeconds,
                "policy", policy, "now", utc(now)));
        return id;
    }

    @Override
    public boolean updateTemplate(
            UUID templateId,
            String code,
            String title,
            int durationSeconds,
            String policy,
            Instant now
    ) {
        return jdbcTemplate.update("""
                UPDATE exam_template
                SET code = :code, title = :title, duration_seconds = :duration,
                    review_policy = :policy, updated_at = :now
                WHERE id = :id AND active = TRUE
                """, Map.of(
                "id", templateId,
                "code", code,
                "title", title,
                "duration", durationSeconds,
                "policy", policy,
                "now", utc(now)
        )) == 1;
    }

    @Override public void clearTemplateItems(UUID templateId) {
        jdbcTemplate.update(
                "DELETE FROM exam_template_question WHERE template_id = :id",
                Map.of("id", templateId)
        );
        jdbcTemplate.update(
                "DELETE FROM exam_template_random_slot WHERE template_id = :id",
                Map.of("id", templateId)
        );
    }

    @Override public boolean archiveTemplate(UUID templateId, Instant now) {
        return jdbcTemplate.update("""
                UPDATE exam_template
                SET active = FALSE,
                    code = LEFT(code, 23) || '_DEL_' || SUBSTRING(id::text, 1, 8),
                    updated_at = :now
                WHERE id = :id AND active = TRUE
                """, Map.of("id", templateId, "now", utc(now))) == 1;
    }

    @Override public int addTemplateQuestions(UUID templateId, List<String> aliases, int pointsEach) {
        int inserted = 0;
        for (int index = 0; index < aliases.size(); index++) {
            inserted += jdbcTemplate.update("""
                    INSERT INTO exam_template_question (template_id, question_version_id, position, points)
                    SELECT :templateId, q.current_version_id, :position, :points
                    FROM question q
                    WHERE q.alias = :alias AND q.current_version_id IS NOT NULL
                    """, Map.of("templateId", templateId, "position", index + 1,
                    "points", pointsEach, "alias", aliases.get(index)));
        }
        return inserted;
    }

    @Override
    public int addTemplateRandomSlots(
            UUID templateId,
            List<ExamQuestionRandomFilter> filters,
            int pointsEach
    ) {
        int inserted = 0;
        for (int index = 0; index < filters.size(); index++) {
            var filter = filters.get(index);
            var parameters = new java.util.HashMap<String, Object>();
            parameters.put("templateId", templateId);
            parameters.put("position", index + 1);
            parameters.put("protocolFamily", nullableVarchar(filter.protocolFamily()));
            parameters.put("protocolType", nullableVarchar(filter.protocolType()));
            parameters.put("points", pointsEach);
            inserted += jdbcTemplate.update("""
                    INSERT INTO exam_template_random_slot (
                        template_id, position, protocol_family, protocol_type, points
                    ) VALUES (
                        :templateId, :position, :protocolFamily, :protocolType, :points
                    )
                    """, parameters);
        }
        return inserted;
    }

    @Override
    public List<ExamTemplateRandomSlot> findTemplateRandomSlots(UUID templateId) {
        return jdbcTemplate.query("""
                SELECT position, protocol_family, protocol_type, points
                FROM exam_template_random_slot
                WHERE template_id = :templateId
                ORDER BY position
                """, Map.of("templateId", templateId), (resultSet, rowNumber) ->
                new ExamTemplateRandomSlot(
                        resultSet.getInt("position"),
                        new ExamQuestionRandomFilter(
                                resultSet.getString("protocol_family"),
                                resultSet.getString("protocol_type")
                        ),
                        resultSet.getInt("points")
                ));
    }

    @Override
    public Optional<String> findRandomQuestionAlias(
            ExamQuestionRandomFilter filter,
            Set<String> excludedAliases
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT q.alias
                FROM question q
                JOIN question_version qv ON qv.id = q.current_version_id
                WHERE q.is_public = TRUE
                  AND q.current_version_id IS NOT NULL
                  AND qv.support_status <> 'DISABLED'
                  AND q.alias NOT IN (:excludedAliases)
                """);
        var parameters = new java.util.HashMap<String, Object>();
        parameters.put("excludedAliases", excludedAliases.isEmpty() ? Set.of("") : excludedAliases);
        if (filter.protocolFamily() != null) {
            sql.append(" AND split_part(q.protocol_type, '_', 1) = :protocolFamily");
            parameters.put("protocolFamily", filter.protocolFamily());
        }
        if (filter.protocolType() != null) {
            sql.append(" AND q.protocol_type = :protocolType");
            parameters.put("protocolType", filter.protocolType());
        }
        sql.append(" ORDER BY RANDOM() LIMIT 1");
        return jdbcTemplate.query(
                sql.toString(),
                parameters,
                resultSet -> resultSet.next()
                        ? Optional.of(resultSet.getString("alias"))
                        : Optional.empty()
        );
    }

    @Override
    public int addSessionQuestions(
            UUID sessionId,
            List<ExamSessionQuestionSelection> selections
    ) {
        int inserted = 0;
        for (var selection : selections) {
            inserted += jdbcTemplate.update("""
                    INSERT INTO exam_session_item (
                        session_id, question_version_id, position, points
                    )
                    SELECT :sessionId, q.current_version_id, :position, :points
                    FROM question q
                    WHERE q.alias = :alias
                      AND q.current_version_id IS NOT NULL
                    """, Map.of(
                    "sessionId", sessionId,
                    "position", selection.position(),
                    "points", selection.points(),
                    "alias", selection.questionAlias()
            ));
        }
        return inserted;
    }

    @Override public UUID createSession(UUID templateId, UUID userId, Instant startedAt, Instant deadlineAt) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO exam_session (id, template_id, user_id, state, started_at, deadline_at)
                VALUES (:id, :templateId, :userId, 'ACTIVE', :startedAt, :deadlineAt)
                """, Map.of("id", id, "templateId", templateId, "userId", userId,
                "startedAt", utc(startedAt), "deadlineAt", utc(deadlineAt)));
        jdbcTemplate.update("""
                INSERT INTO exam_session_item (session_id, question_version_id, position, points)
                SELECT :sessionId, question_version_id, position, points
                FROM exam_template_question WHERE template_id = :templateId
                """, Map.of("sessionId", id, "templateId", templateId));
        return id;
    }

    @Override public Optional<ExamSession> findSession(UUID sessionId, UUID userId, Instant now) {
        jdbcTemplate.update("""
                UPDATE exam_session SET state = 'EXPIRED', finished_at = deadline_at
                WHERE id = :id AND user_id = :userId AND state = 'ACTIVE' AND deadline_at <= :now
                """, Map.of("id", sessionId, "userId", userId, "now", utc(now)));
        return jdbcTemplate.query("""
                SELECT es.id, es.template_id, et.title, es.state, et.review_policy,
                       es.started_at, es.deadline_at, es.finished_at
                FROM exam_session es JOIN exam_template et ON et.id = es.template_id
                WHERE es.id = :id AND es.user_id = :userId
                """, Map.of("id", sessionId, "userId", userId), rs -> {
                    if (!rs.next()) return Optional.empty();
                    String state = rs.getString("state");
                    String policy = rs.getString("review_policy");
                    List<ExamSessionItem> items = items(sessionId);
                    int total = items.stream().mapToInt(ExamSessionItem::points).sum();
                    int score = items.stream().filter(item -> item.verdict() == Verdict.ACCEPTED)
                            .mapToInt(ExamSessionItem::points).sum();
                    Instant deadline = rs.getObject("deadline_at", OffsetDateTime.class).toInstant();
                    boolean review = "AFTER_FINISH".equals(policy) && !"ACTIVE".equals(state)
                            || "AFTER_DEADLINE".equals(policy) && !now.isBefore(deadline);
                    OffsetDateTime finished = rs.getObject("finished_at", OffsetDateTime.class);
                    return Optional.of(new ExamSession(rs.getObject("id", UUID.class),
                            rs.getObject("template_id", UUID.class), rs.getString("title"), state, policy,
                            rs.getObject("started_at", OffsetDateTime.class).toInstant(), deadline,
                            finished == null ? null : finished.toInstant(), score, total, review, items));
                });
    }

    @Override
    public List<ExamAccessTarget> findAccessTargets(
            UUID sessionId, UUID userId, Instant now
    ) {
        return jdbcTemplate.query("""
                SELECT es.id AS session_id, esi.position, esi.question_version_id,
                       q.alias, q.title, q.protocol_type, es.deadline_at
                FROM exam_session es
                JOIN exam_session_item esi ON esi.session_id = es.id
                JOIN question_version qv ON qv.id = esi.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE es.id = :id AND es.user_id = :userId AND es.state = 'ACTIVE'
                  AND es.deadline_at > :now
                ORDER BY esi.position
                """, Map.of("id", sessionId, "userId", userId, "now", utc(now)),
                (rs, row) -> accessTarget(rs));
    }

    @Override
    public Optional<ExamAccessTarget> findAccessTarget(
            UUID sessionId, UUID userId, int position, Instant now
    ) {
        return jdbcTemplate.query("""
                SELECT es.id AS session_id, esi.position, esi.question_version_id,
                       q.alias, q.title, q.protocol_type, es.deadline_at
                FROM exam_session es
                JOIN exam_session_item esi ON esi.session_id = es.id
                JOIN question_version qv ON qv.id = esi.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE es.id = :id AND es.user_id = :userId AND es.state = 'ACTIVE'
                  AND es.deadline_at > :now AND esi.position = :position
                """, Map.of("id", sessionId, "userId", userId,
                        "position", position, "now", utc(now)),
                rs -> rs.next() ? Optional.of(accessTarget(rs)) : Optional.empty());
    }

    @Override
    public boolean attachAccess(UUID sessionId, int position, UUID accessId) {
        return jdbcTemplate.update("""
                UPDATE exam_session_item
                SET question_access_id = COALESCE(question_access_id, :accessId)
                WHERE session_id = :id AND position = :position
                """, Map.of("accessId", accessId, "id", sessionId, "position", position)) == 1;
    }

    @Override public Optional<String> findItemAlias(UUID sessionId, UUID userId, int position, Instant now) {
        return jdbcTemplate.query("""
                SELECT q.alias FROM exam_session es
                JOIN exam_session_item esi ON esi.session_id = es.id
                JOIN question_version qv ON qv.id = esi.question_version_id
                JOIN question q ON q.id = qv.question_id
                WHERE es.id = :id AND es.user_id = :userId AND es.state = 'ACTIVE'
                  AND es.deadline_at > :now AND esi.position = :position AND esi.attempt_id IS NULL
                """, Map.of("id", sessionId, "userId", userId, "position", position, "now", utc(now)),
                rs -> rs.next() ? Optional.of(rs.getString("alias")) : Optional.empty());
    }

    @Override public boolean attachAttempt(UUID sessionId, int position, UUID attemptId) {
        return jdbcTemplate.update("""
                UPDATE exam_session_item SET attempt_id = :attemptId
                WHERE session_id = :id AND position = :position AND attempt_id IS NULL
                """, Map.of("attemptId", attemptId, "id", sessionId, "position", position)) == 1;
    }

    @Override public boolean finishSession(UUID sessionId, UUID userId, Instant now) {
        return jdbcTemplate.update("""
                UPDATE exam_session SET state = 'FINISHED', finished_at = :now
                WHERE id = :id AND user_id = :userId AND state = 'ACTIVE'
                """, Map.of("id", sessionId, "userId", userId, "now", utc(now))) == 1;
    }

    private List<ExamSessionItem> items(UUID sessionId) {
        return jdbcTemplate.query("""
                SELECT esi.position, q.alias, q.title, qv.statement_html,
                       q.protocol_type, esi.points,
                       esi.question_access_id, qa.qcode,
                       COALESCE(latest_attempt.id, esi.attempt_id) AS attempt_id,
                       COALESCE(latest_attempt.verdict, legacy_attempt.verdict) AS verdict
                FROM exam_session_item esi
                JOIN question_version qv ON qv.id = esi.question_version_id
                JOIN question q ON q.id = qv.question_id
                LEFT JOIN question_access qa ON qa.id = esi.question_access_id
                LEFT JOIN attempt legacy_attempt ON legacy_attempt.id = esi.attempt_id
                LEFT JOIN LATERAL (
                    SELECT a.id, a.verdict
                    FROM attempt a
                    WHERE qa.id IS NOT NULL
                      AND a.user_id = qa.user_id
                      AND a.question_version_id = qa.question_version_id
                      AND a.runtime_qcode_hash = qa.qcode_hash
                    ORDER BY (a.verdict = 'ACCEPTED') DESC NULLS LAST,
                             a.finished_at DESC NULLS LAST, a.started_at DESC
                    LIMIT 1
                ) latest_attempt ON TRUE
                WHERE esi.session_id = :id ORDER BY esi.position
                """, Map.of("id", sessionId), (rs, row) -> {
                    String verdict = rs.getString("verdict");
                    return new ExamSessionItem(rs.getInt("position"), rs.getString("alias"),
                            rs.getString("title"), rs.getString("statement_html"),
                            ProtocolType.valueOf(rs.getString("protocol_type")),
                            rs.getInt("points"), rs.getObject("question_access_id", UUID.class),
                            rs.getString("qcode"), rs.getObject("attempt_id", UUID.class),
                            verdict == null ? null : Verdict.valueOf(verdict));
                });
    }

    private ExamAccessTarget accessTarget(ResultSet rs) throws SQLException {
        return new ExamAccessTarget(
                rs.getObject("session_id", UUID.class),
                rs.getInt("position"),
                rs.getObject("question_version_id", UUID.class),
                rs.getString("alias"),
                rs.getString("title"),
                ProtocolType.valueOf(rs.getString("protocol_type")),
                rs.getObject("deadline_at", OffsetDateTime.class).toInstant()
        );
    }

    private ExamTemplate template(ResultSet rs) throws SQLException {
        return new ExamTemplate(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getString("title"), rs.getInt("duration_seconds"), rs.getString("review_policy"),
                rs.getInt("question_count"), rs.getInt("total_points"));
    }
    private Object nullableVarchar(String value) {
        return value == null
                ? new org.springframework.jdbc.core.SqlParameterValue(java.sql.Types.VARCHAR, null)
                : value;
    }
    private OffsetDateTime utc(Instant value) { return OffsetDateTime.ofInstant(value, ZoneOffset.UTC); }
}
