package vn.edu.ptit.npoj.persistence.leaderboard;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardRepository;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardModels.*;

@Repository
public class JdbcLeaderboardRepository implements LeaderboardRepository {
    private static final String PRACTICE = """
            WITH practice_attempts AS (
                SELECT a.user_id, a.verdict, a.finished_at, q.id AS question_id,
                       q.alias, q.title, q.protocol_type, q.level
                FROM attempt a
                JOIN question_version v ON v.id = a.question_version_id
                JOIN question q ON q.id = v.question_id
                WHERE a.state = 'CLOSED' AND a.verdict IS NOT NULL AND a.verdict <> 'SERVER_ERROR'
                  AND NOT EXISTS (SELECT 1 FROM exam_session_item ei WHERE ei.attempt_id = a.id)
                  AND (EXISTS (
                      SELECT 1 FROM question_access qa WHERE qa.user_id = a.user_id
                      AND qa.question_version_id = a.question_version_id AND qa.qcode_hash = a.runtime_qcode_hash
                      AND qa.scope_type = 'PRACTICE'
                  ) OR NOT EXISTS (
                      SELECT 1 FROM question_access qa WHERE qa.user_id = a.user_id
                      AND qa.question_version_id = a.question_version_id AND qa.qcode_hash = a.runtime_qcode_hash
                  ))
            ), practice_stats AS (
                SELECT user_id, COUNT(DISTINCT question_id) FILTER (WHERE verdict = 'ACCEPTED') AS solved_count,
                       COUNT(DISTINCT question_id) AS attempted_count, COUNT(*) AS submissions,
                       COUNT(*) FILTER (WHERE verdict = 'ACCEPTED') AS accepted_submissions,
                       MAX(finished_at) FILTER (WHERE verdict = 'ACCEPTED') AS last_accepted_at
                FROM practice_attempts GROUP BY user_id
            ), ranked AS (
                SELECT DENSE_RANK() OVER (ORDER BY COALESCE(s.solved_count, 0) DESC,
                                                  COALESCE(s.submissions, 0) ASC) AS ranking,
                       u.id AS user_id, u.student_code, u.display_name,
                       COALESCE(s.solved_count, 0) AS solved_count, COALESCE(s.attempted_count, 0) AS attempted_count,
                       COALESCE(s.submissions, 0) AS submissions, COALESCE(s.accepted_submissions, 0) AS accepted_submissions,
                       s.last_accepted_at
                FROM app_user u LEFT JOIN practice_stats s ON s.user_id = u.id
                WHERE u.role = 'USER' AND u.status IN ('ACTIVE', 'DISABLED')
            )
            """;
    private static final String SOLVED = PRACTICE + """
            , solved AS (
                SELECT question_id, alias, title, protocol_type, level, COUNT(*) AS submissions,
                       MIN(finished_at) FILTER (WHERE verdict = 'ACCEPTED') AS first_accepted_at,
                       MAX(finished_at) FILTER (WHERE verdict = 'ACCEPTED') AS last_accepted_at
                FROM practice_attempts WHERE user_id = :userId
                GROUP BY question_id, alias, title, protocol_type, level
                HAVING COUNT(*) FILTER (WHERE verdict = 'ACCEPTED') > 0
            )
            """;
    private static final String CONTESTS = """
            SELECT et.id, et.code, et.title, et.active,
                   (SELECT COUNT(DISTINCT es.user_id) FROM exam_session es JOIN app_user u ON u.id = es.user_id
                    WHERE es.template_id = et.id AND u.role = 'USER') AS participant_count
            FROM exam_template et
            """;
    private static final String CONTEST = """
            WITH eligible_attempts AS (
                SELECT ei.session_id, ei.position, a.id, a.verdict, a.finished_at
                FROM exam_session es
                JOIN exam_session_item ei ON ei.session_id = es.id
                LEFT JOIN question_access qa ON qa.id = ei.question_access_id
                JOIN attempt a ON a.user_id = es.user_id AND a.question_version_id = ei.question_version_id
                  AND (a.id = ei.attempt_id OR (qa.id IS NOT NULL AND a.runtime_qcode_hash = qa.qcode_hash))
                WHERE es.template_id = :contestId AND a.state = 'CLOSED'
                  AND a.verdict IS NOT NULL AND a.verdict <> 'SERVER_ERROR'
                  AND a.started_at >= es.started_at
                  AND a.finished_at <= LEAST(es.deadline_at, COALESCE(es.finished_at, :now))
            ), first_accepted AS (
                SELECT session_id, position, MIN(finished_at) AS accepted_at
                FROM eligible_attempts WHERE verdict = 'ACCEPTED' GROUP BY session_id, position
            ), item_scores AS (
                SELECT ei.session_id, ei.position, q.alias, q.title, ei.points, fa.accepted_at,
                       COUNT(ea.id) AS submissions,
                       COUNT(ea.id) FILTER (WHERE ea.verdict <> 'ACCEPTED'
                         AND (fa.accepted_at IS NULL OR ea.finished_at <= fa.accepted_at)) AS wrong_attempts
                FROM exam_session es JOIN exam_session_item ei ON ei.session_id = es.id
                JOIN question_version v ON v.id = ei.question_version_id JOIN question q ON q.id = v.question_id
                LEFT JOIN eligible_attempts ea ON ea.session_id = ei.session_id AND ea.position = ei.position
                LEFT JOIN first_accepted fa ON fa.session_id = ei.session_id AND fa.position = ei.position
                WHERE es.template_id = :contestId
                GROUP BY ei.session_id, ei.position, q.alias, q.title, ei.points, fa.accepted_at
            ), session_scores AS (
                SELECT es.id AS session_id, es.user_id, u.student_code, u.display_name, es.started_at,
                       CASE WHEN es.state = 'ACTIVE' AND es.deadline_at <= :now THEN 'EXPIRED' ELSE es.state END AS state,
                       CASE WHEN es.state = 'ACTIVE' AND es.deadline_at <= :now THEN es.deadline_at ELSE es.finished_at END AS finished_at,
                       COALESCE(SUM(CASE WHEN i.accepted_at IS NOT NULL THEN i.points ELSE 0 END), 0) AS score,
                       COALESCE(SUM(i.points), 0) AS total_points, COUNT(i.accepted_at) AS solved_count,
                       COALESCE(SUM(CASE WHEN i.accepted_at IS NOT NULL THEN
                         CAST(EXTRACT(EPOCH FROM (i.accepted_at - es.started_at)) AS BIGINT) + 1200 * i.wrong_attempts
                         ELSE 0 END), 0) AS penalty_seconds
                FROM exam_session es JOIN app_user u ON u.id = es.user_id
                LEFT JOIN item_scores i ON i.session_id = es.id
                WHERE es.template_id = :contestId AND u.role = 'USER'
                GROUP BY es.id, es.user_id, u.student_code, u.display_name, es.started_at, es.state, es.deadline_at, es.finished_at
            ), choices AS (
                SELECT s.*, ROW_NUMBER() OVER (PARTITION BY user_id ORDER BY score DESC, penalty_seconds ASC,
                                             started_at ASC, session_id ASC) AS choice FROM session_scores s
            ), ranked AS (
                SELECT c.*, DENSE_RANK() OVER (ORDER BY score DESC, penalty_seconds ASC) AS ranking
                FROM choices c WHERE choice = 1
            )
            """;
    private static final String SEARCH = " WHERE LOWER(student_code) LIKE :keyword OR LOWER(display_name) LIKE :keyword ";
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcLeaderboardRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public Page<PracticeRow> practice(String keyword, int page, int size) {
        var params = parameters(keyword, page, size);
        long total = jdbc.queryForObject(PRACTICE + " SELECT COUNT(*) FROM ranked " + SEARCH, params, Long.class);
        var rows = jdbc.query(PRACTICE + " SELECT * FROM ranked " + SEARCH
                + " ORDER BY ranking, student_code, user_id LIMIT :limit OFFSET :offset", params, (rs, row) -> practiceRow(rs));
        return new Page<>(rows, page, size, total);
    }

    @Override public Optional<PracticeDetail> practiceUser(UUID userId, int page, int size) {
        var params = new HashMap<String, Object>(parameters("", page, size)); params.put("userId", userId);
        var users = jdbc.query(PRACTICE + " SELECT * FROM ranked WHERE user_id = :userId", params, (rs, row) -> practiceRow(rs));
        if (users.isEmpty()) return Optional.empty();
        var questions = jdbc.query(SOLVED + " SELECT * FROM solved ORDER BY first_accepted_at DESC, alias LIMIT :limit OFFSET :offset",
                params, (rs, row) -> new SolvedQuestion(rs.getString("alias"), rs.getString("title"), rs.getString("protocol_type"),
                        rs.getString("level"), rs.getLong("submissions"), instant(rs, "first_accepted_at"), instant(rs, "last_accepted_at")));
        var protocols = jdbc.query(SOLVED + " SELECT protocol_type AS label, COUNT(*) AS solved_count FROM solved GROUP BY protocol_type ORDER BY label",
                params, (rs, row) -> new Breakdown(rs.getString("label"), rs.getLong("solved_count")));
        var levels = jdbc.query(SOLVED + " SELECT level AS label, COUNT(*) AS solved_count FROM solved GROUP BY level ORDER BY label",
                params, (rs, row) -> new Breakdown(rs.getString("label"), rs.getLong("solved_count")));
        PracticeRow user = users.get(0);
        return Optional.of(new PracticeDetail(user, protocols, levels, new Page<>(questions, page, size, user.solvedCount())));
    }

    @Override public List<ContestSummary> contests() {
        return jdbc.query(CONTESTS + " ORDER BY et.created_at DESC, et.id", Map.of(), (rs, row) -> contestSummary(rs));
    }

    @Override public Optional<ContestBoard> contest(UUID contestId, String keyword, int page, int size, Instant now) {
        var params = new HashMap<String, Object>(parameters(keyword, page, size));
        params.put("contestId", contestId); params.put("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC));
        var contests = jdbc.query(CONTESTS + " WHERE et.id = :contestId", params, (rs, row) -> contestSummary(rs));
        if (contests.isEmpty()) return Optional.empty();
        long total = jdbc.queryForObject(CONTEST + " SELECT COUNT(*) FROM ranked " + SEARCH, params, Long.class);
        var rows = jdbc.query(CONTEST + " SELECT * FROM ranked " + SEARCH
                + " ORDER BY ranking, student_code, user_id LIMIT :limit OFFSET :offset", params, (rs, row) -> new ContestRow(
                        rs.getLong("ranking"), rs.getObject("user_id", UUID.class), rs.getString("student_code"), rs.getString("display_name"),
                        rs.getObject("session_id", UUID.class), rs.getString("state"), instant(rs, "started_at"), instant(rs, "finished_at"),
                        rs.getLong("score"), rs.getLong("total_points"), rs.getLong("solved_count"), rs.getLong("penalty_seconds"), List.of()));
        if (!rows.isEmpty()) {
            params.put("sessionIds", rows.stream().map(ContestRow::sessionId).toList());
            Map<UUID, List<ContestProblem>> problems = new HashMap<>();
            jdbc.query(CONTEST + " SELECT * FROM item_scores WHERE session_id IN (:sessionIds) ORDER BY session_id, position", params,
                    (org.springframework.jdbc.core.RowCallbackHandler) rs -> problems.computeIfAbsent(rs.getObject("session_id", UUID.class), ignored -> new ArrayList<>())
                            .add(new ContestProblem(rs.getInt("position"), rs.getString("alias"), rs.getString("title"), rs.getInt("points"),
                                    rs.getLong("submissions"), rs.getLong("wrong_attempts"), instant(rs, "accepted_at"))));
            rows = rows.stream().map(row -> new ContestRow(row.rank(), row.userId(), row.studentCode(), row.displayName(), row.sessionId(),
                    row.state(), row.startedAt(), row.finishedAt(), row.score(), row.totalPoints(), row.solvedCount(), row.penaltySeconds(),
                    List.copyOf(problems.getOrDefault(row.sessionId(), List.of())))).toList();
        }
        return Optional.of(new ContestBoard(contests.get(0), new Page<>(rows, page, size, total)));
    }

    private Map<String, Object> parameters(String keyword, int page, int size) {
        return Map.of("keyword", "%" + keyword + "%", "limit", size, "offset", (long) page * size);
    }
    private PracticeRow practiceRow(ResultSet rs) throws SQLException {
        return new PracticeRow(rs.getLong("ranking"), rs.getObject("user_id", UUID.class), rs.getString("student_code"), rs.getString("display_name"),
                rs.getLong("solved_count"), rs.getLong("attempted_count"), rs.getLong("submissions"), rs.getLong("accepted_submissions"), instant(rs, "last_accepted_at"));
    }
    private ContestSummary contestSummary(ResultSet rs) throws SQLException {
        return new ContestSummary(rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("title"), rs.getBoolean("active"), rs.getLong("participant_count"));
    }
    private Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class); return value == null ? null : value.toInstant();
    }
}
