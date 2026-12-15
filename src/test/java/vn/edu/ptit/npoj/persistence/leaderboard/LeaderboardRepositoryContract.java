package vn.edu.ptit.npoj.persistence.leaderboard;

import static org.assertj.core.api.Assertions.*;
import java.time.*;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

abstract class LeaderboardRepositoryContract {
    protected abstract DataSource dataSource();
    private JdbcTemplate jdbc;
    private JdbcLeaderboardRepository repository;
    private final Map<UUID, String> hashes = new HashMap<>();
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    @BeforeEach
    void schema() {
        var source = dataSource(); jdbc = new JdbcTemplate(source);
        repository = new JdbcLeaderboardRepository(new NamedParameterJdbcTemplate(source));
        jdbc.execute("CREATE TABLE app_user (id UUID PRIMARY KEY, student_code VARCHAR(32), display_name VARCHAR(120), role VARCHAR(16), status VARCHAR(16))");
        jdbc.execute("CREATE TABLE question (id UUID PRIMARY KEY, alias VARCHAR(64), title VARCHAR(255), protocol_type VARCHAR(40), level VARCHAR(16))");
        jdbc.execute("CREATE TABLE question_version (id UUID PRIMARY KEY, question_id UUID)");
        jdbc.execute("CREATE TABLE question_access (id UUID PRIMARY KEY, user_id UUID, question_version_id UUID, qcode_hash CHAR(64), scope_type VARCHAR(16))");
        jdbc.execute("CREATE TABLE attempt (id UUID PRIMARY KEY, user_id UUID, question_version_id UUID, runtime_qcode_hash CHAR(64), state VARCHAR(32), verdict VARCHAR(32), started_at TIMESTAMP WITH TIME ZONE, finished_at TIMESTAMP WITH TIME ZONE)");
        jdbc.execute("CREATE TABLE exam_template (id UUID PRIMARY KEY, code VARCHAR(40), title VARCHAR(200), active BOOLEAN, created_at TIMESTAMP WITH TIME ZONE)");
        jdbc.execute("CREATE TABLE exam_session (id UUID PRIMARY KEY, template_id UUID, user_id UUID, state VARCHAR(16), started_at TIMESTAMP WITH TIME ZONE, deadline_at TIMESTAMP WITH TIME ZONE, finished_at TIMESTAMP WITH TIME ZONE)");
        jdbc.execute("CREATE TABLE exam_session_item (session_id UUID, question_version_id UUID, position INT, points INT, question_access_id UUID, attempt_id UUID)");
    }

    @Test
    void practiceCountsDistinctQuestionsAcrossVersionsAndExcludesContestsServerErrorsAndUnjudgedAttempts() {
        var alice = user("ALICE", "USER", "ACTIVE"); var bob = user("BOB", "USER", "ACTIVE");
        user("ZERO", "USER", "ACTIVE"); user("DISABLED", "USER", "DISABLED");
        var admin = user("ADMIN", "ADMIN", "ACTIVE"); user("PENDING", "USER", "PENDING");
        var questionA = question("Q1001"); var versionA = version(questionA); var versionA2 = version(questionA);
        var versionB = version(question("Q1002"));
        var aliceA = access(alice, versionA, "PRACTICE"); var aliceA2 = access(alice, versionA2, "PRACTICE");
        var aliceB = access(alice, versionB, "PRACTICE");
        attempt(alice, versionA, aliceA, "ACCEPTED", NOW.minusSeconds(300));
        attempt(alice, versionA, aliceA, "ACCEPTED", NOW.minusSeconds(200));
        attempt(alice, versionA2, aliceA2, "ACCEPTED", NOW.minusSeconds(100));
        attempt(alice, versionA, null, "ACCEPTED", NOW.minusSeconds(50)); // pre-stable-qCode practice history
        attempt(alice, versionB, aliceB, "WRONG_ANSWER", NOW.minusSeconds(20));
        attempt(alice, versionB, aliceB, "SERVER_ERROR", NOW.minusSeconds(10));
        attempt(alice, versionB, aliceB, null, null);
        attempt(bob, versionA, access(bob, versionA, "PRACTICE"), "ACCEPTED", NOW.minusSeconds(200));
        attempt(bob, versionB, access(bob, versionB, "PRACTICE"), "ACCEPTED", NOW.minusSeconds(100));
        attempt(admin, versionA, access(admin, versionA, "PRACTICE"), "ACCEPTED", NOW);
        var contest = template(); var session = session(contest, alice, NOW.minusSeconds(1000), NOW.plusSeconds(1000), null);
        var examAccess = access(alice, versionB, "EXAM");
        item(session, versionB, 1, 10, examAccess, null);
        attempt(alice, versionB, examAccess, "ACCEPTED", NOW.minusSeconds(30));
        UUID legacyExam = attempt(alice, versionB, null, "ACCEPTED", NOW.minusSeconds(25));
        item(session, versionB, 2, 10, null, legacyExam);

        var board = repository.practice("", 0, 25);
        assertThat(board.totalElements()).isEqualTo(4);
        assertThat(board.content()).extracting(row -> row.studentCode()).containsExactly("BOB", "ALICE", "DISABLED", "ZERO");
        var aliceRow = board.content().get(1);
        assertThat(aliceRow.solvedCount()).isEqualTo(1); assertThat(aliceRow.attemptedCount()).isEqualTo(2);
        assertThat(aliceRow.submissions()).isEqualTo(5); assertThat(aliceRow.acceptedSubmissions()).isEqualTo(4);
        assertThat(aliceRow.rank()).isEqualTo(2);
        assertThat(board.content().get(2).rank()).isEqualTo(board.content().get(3).rank());
        assertThat(repository.practice("alice", 0, 1).content()).singleElement().satisfies(row -> assertThat(row.rank()).isEqualTo(2));
        assertThat(repository.practice("", 1, 1).content()).singleElement().satisfies(row -> assertThat(row.userId()).isEqualTo(alice));
        var stats = repository.practiceUser(alice, 0, 25).orElseThrow();
        assertThat(stats.solvedQuestions().totalElements()).isEqualTo(1);
        assertThat(stats.solvedQuestions().content()).singleElement().satisfies(question -> {
            assertThat(question.alias()).isEqualTo("Q1001"); assertThat(question.submissions()).isEqualTo(4);
            assertThat(question.firstAcceptedAt()).isEqualTo(NOW.minusSeconds(300));
            assertThat(question.lastAcceptedAt()).isEqualTo(NOW.minusSeconds(50));
        });
        assertThat(stats.protocols()).singleElement().satisfies(group -> assertThat(group.solvedCount()).isEqualTo(1));
        assertThat(stats.levels()).singleElement().satisfies(group -> assertThat(group.label()).isEqualTo("EASY"));
        assertThat(repository.practiceUser(admin, 0, 25)).isEmpty();
        assertThat(repository.practiceUser(UUID.randomUUID(), 0, 25)).isEmpty();
    }

    @Test
    void contestSelectsTheBestSessionUsesSnapshotPointsAndCountsOnlyPreAcPenaltyWithinTheSessionWindow() {
        UUID alice = user("ALICE", "USER", "ACTIVE"), bob = user("BOB", "USER", "ACTIVE"), cara = user("CARA", "USER", "ACTIVE");
        var admin = user("ADMIN", "ADMIN", "ACTIVE"); var contest = template();
        var a = version(question("Q1001")); var b = version(question("Q1002")); var randomQuestion = version(question("Q1003"));
        Instant start = NOW.minusSeconds(3600);
        var old = session(contest, alice, start.minusSeconds(7200), start.minusSeconds(3600), start.minusSeconds(4000));
        var oldAccess = access(alice, a, "EXAM"); item(old, a, 1, 10, oldAccess, null);
        attempt(alice, a, oldAccess, "ACCEPTED", start.minusSeconds(7000));
        var best = session(contest, alice, start, NOW.plusSeconds(3600), start.plusSeconds(1800));
        var aliceA = access(alice, a, "EXAM"); var aliceB = access(alice, b, "EXAM");
        item(best, a, 1, 10, aliceA, null); item(best, b, 2, 20, aliceB, null);
        attempt(alice, a, aliceA, "WRONG_ANSWER", start.plusSeconds(60));
        attempt(alice, a, aliceA, "ACCEPTED", start.plusSeconds(600));
        attempt(alice, a, aliceA, "WRONG_ANSWER", start.plusSeconds(650)); // after AC: no penalty
        attempt(alice, b, aliceB, "ACCEPTED", start.plusSeconds(1200));
        attempt(alice, b, aliceB, "ACCEPTED", start.plusSeconds(2000)); // after finish: ignored
        var bobSession = session(contest, bob, start, NOW.plusSeconds(3600), null);
        var bobA = access(bob, a, "EXAM"); var bobB = access(bob, randomQuestion, "EXAM");
        var legacy = attempt(bob, a, null, "ACCEPTED", start.plusSeconds(600));
        item(bobSession, a, 1, 10, null, legacy); item(bobSession, randomQuestion, 2, 20, bobB, null);
        attempt(bob, randomQuestion, bobB, "SERVER_ERROR", start.plusSeconds(10));
        attempt(bob, randomQuestion, bobB, "ACCEPTED", start.plusSeconds(1800));
        var expired = session(contest, cara, start.minusSeconds(3600), start, null);
        var caraA = access(cara, a, "EXAM"); var caraB = access(cara, b, "EXAM");
        item(expired, a, 1, 10, caraA, null); item(expired, b, 2, 20, caraB, null);
        attempt(cara, a, caraA, "ACCEPTED", start.minusSeconds(3000));
        attempt(cara, b, caraB, "ACCEPTED", start.plusSeconds(1)); // after deadline: ignored
        var adminSession = session(contest, admin, start, NOW.plusSeconds(3600), null);
        var adminA = access(admin, a, "EXAM"); item(adminSession, a, 1, 1000, adminA, null);
        attempt(admin, a, adminA, "ACCEPTED", start.plusSeconds(5));
        var board = repository.contest(contest, "", 0, 25, NOW).orElseThrow();
        assertThat(board.contest().participantCount()).isEqualTo(3);
        assertThat(board.standings().content()).extracting(row -> row.studentCode()).containsExactly("BOB", "ALICE", "CARA");
        var aliceRow = board.standings().content().get(1);
        assertThat(aliceRow.sessionId()).isEqualTo(best); assertThat(aliceRow.score()).isEqualTo(30);
        assertThat(aliceRow.totalPoints()).isEqualTo(30); assertThat(aliceRow.penaltySeconds()).isEqualTo(3000);
        assertThat(aliceRow.problems().get(0).wrongAttempts()).isEqualTo(1);
        assertThat(aliceRow.problems().get(0).submissions()).isEqualTo(3);
        assertThat(aliceRow.problems().get(1).submissions()).isEqualTo(1);
        assertThat(board.standings().content().get(0).penaltySeconds()).isEqualTo(2400);
        assertThat(board.standings().content().get(0).problems().get(1).alias()).isEqualTo("Q1003");
        assertThat(board.standings().content().get(2).state()).isEqualTo("EXPIRED");
        assertThat(board.standings().content().get(2).score()).isEqualTo(10);
        assertThat(repository.contest(contest, "alice", 0, 1, NOW).orElseThrow().standings().content())
                .singleElement().satisfies(row -> assertThat(row.rank()).isEqualTo(2));
        assertThat(repository.contest(UUID.randomUUID(), "", 0, 25, NOW)).isEmpty();
        assertThat(repository.contests()).singleElement().satisfies(row -> assertThat(row.participantCount()).isEqualTo(3));
    }

    private UUID user(String code, String role, String status) { UUID id = UUID.randomUUID(); jdbc.update("INSERT INTO app_user VALUES (?, ?, ?, ?, ?)", id, code, "User " + code, role, status); return id; }
    private UUID question(String alias) { UUID id = UUID.randomUUID(); jdbc.update("INSERT INTO question VALUES (?, ?, ?, 'TCP_DATA', 'EASY')", id, alias, "Title " + alias); return id; }
    private UUID version(UUID question) { UUID id = UUID.randomUUID(); jdbc.update("INSERT INTO question_version VALUES (?, ?)", id, question); return id; }
    private UUID access(UUID user, UUID version, String scope) {
        UUID id = UUID.randomUUID(); String hash = UUID.randomUUID().toString().replace("-", "").repeat(2); hashes.put(id, hash);
        jdbc.update("INSERT INTO question_access VALUES (?, ?, ?, ?, ?)", id, user, version, hash, scope); return id;
    }
    private UUID attempt(UUID user, UUID version, UUID access, String verdict, Instant finished) {
        UUID id = UUID.randomUUID(); String hash = access == null ? UUID.randomUUID().toString().replace("-", "").repeat(2) : hashes.get(access);
        jdbc.update("INSERT INTO attempt VALUES (?, ?, ?, ?, ?, ?, ?, ?)", id, user, version, hash,
                verdict == null ? "TOKEN_ISSUED" : "CLOSED", verdict, utc(finished == null ? NOW : finished.minusSeconds(1)), utc(finished));
        return id;
    }
    private UUID template() { UUID id = UUID.randomUUID(); jdbc.update("INSERT INTO exam_template VALUES (?, 'CONTEST', 'Test contest', false, ?)", id, utc(NOW)); return id; }
    private UUID session(UUID contest, UUID user, Instant start, Instant end, Instant finished) {
        UUID id = UUID.randomUUID(); jdbc.update("INSERT INTO exam_session VALUES (?, ?, ?, ?, ?, ?, ?)", id, contest, user,
                finished == null ? "ACTIVE" : "FINISHED", utc(start), utc(end), utc(finished)); return id;
    }
    private void item(UUID session, UUID version, int position, int points, UUID access, UUID legacy) {
        jdbc.update("INSERT INTO exam_session_item VALUES (?, ?, ?, ?, ?, ?)", session, version, position, points, access, legacy);
    }
    private OffsetDateTime utc(Instant value) { return value == null ? null : value.atOffset(ZoneOffset.UTC); }
}
