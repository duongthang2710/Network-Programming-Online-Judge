package vn.edu.ptit.npoj.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;
import vn.edu.ptit.npoj.domain.exam.ExamSessionQuestionSelection;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSource;
import vn.edu.ptit.npoj.persistence.attempt.JdbcAttemptRepository;
import vn.edu.ptit.npoj.persistence.attempt.JdbcNetworkAttemptRepository;
import vn.edu.ptit.npoj.persistence.question.JdbcQuestionCatalogRepository;
import vn.edu.ptit.npoj.persistence.question.JdbcQuestionImportRepository;
import vn.edu.ptit.npoj.persistence.exam.JdbcExamRepository;
import vn.edu.ptit.npoj.persistence.security.JdbcRateLimitStore;

@Testcontainers(disabledWithoutDocker = true)
class DatabaseMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine");

    @BeforeAll
    static void migrate() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .load()
                .migrate();
    }

    @Test
    void createsCoreTablesOnPostgreSql() throws Exception {
        try (var connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             var statement = connection.prepareStatement(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'");
             var resultSet = statement.executeQuery()) {

            var tables = new java.util.HashSet<String>();
            while (resultSet.next()) {
                tables.add(resultSet.getString(1));
            }

            assertThat(tables).containsAll(Set.of(
                    "app_user",
                    "question",
                    "question_version",
                    "attempt",
                    "attempt_event",
                    "question_access",
                    "exam_template_random_slot",
                    "exam_session_item",
                    "account_review_event",
                    "api_rate_limit_bucket",
                    "spring_session",
                    "spring_session_attributes",
                    "account_login_session",
                    "flyway_schema_history"
            ));
        }
    }

    @Test
    void sharesRateLimitCountersThroughPostgreSql() {
        var dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        );
        var store = new JdbcRateLimitStore(new NamedParameterJdbcTemplate(dataSource));
        String key = "auth:203.0.113." + java.util.concurrent.ThreadLocalRandom.current().nextInt(256);

        assertThat(store.increment(key, 123L, 2))
                .isEqualTo(new vn.edu.ptit.npoj.security.RateLimitStore.RateLimitDecision(true, 1));
        assertThat(store.increment(key, 123L, 2))
                .isEqualTo(new vn.edu.ptit.npoj.security.RateLimitStore.RateLimitDecision(true, 0));
        assertThat(store.increment(key, 123L, 2).allowed()).isFalse();
        assertThat(store.deleteBefore(124L)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void publishesThreeWebSocketExercisesWithCurrentVersions() {
        var jdbc = new org.springframework.jdbc.core.JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        assertThat(jdbc.queryForList("SELECT q.alias FROM question q JOIN question_version v "
                + "ON v.id = q.current_version_id WHERE q.protocol_type = 'WEBSOCKET' AND q.is_public "
                + "AND v.support_status = 'SUPPORTED' ORDER BY q.alias", String.class))
                .containsExactly("Q2901", "Q2902", "Q2903");
    }

    @Test
    void restoresAuthenticatedSessionFromPostgreSqlWithANewRepository() {
        var dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var jdbc = new org.springframework.jdbc.core.JdbcTemplate(dataSource);
        var transactions = new org.springframework.transaction.support.TransactionTemplate(
                new org.springframework.jdbc.datasource.DataSourceTransactionManager(dataSource));
        var writer = new org.springframework.session.jdbc.JdbcIndexedSessionRepository(jdbc, transactions);
        writer.setDefaultMaxInactiveInterval(java.time.Duration.ofDays(30));
        var reader = new org.springframework.session.jdbc.JdbcIndexedSessionRepository(jdbc, transactions);
        assertSessionRoundTrip(writer, reader, jdbc);
    }

    private <S extends org.springframework.session.Session> void assertSessionRoundTrip(
            org.springframework.session.SessionRepository<S> writer,
            org.springframework.session.SessionRepository<S> reader,
            org.springframework.jdbc.core.JdbcTemplate jdbc) {
        var session = writer.createSession();
        var principal = new vn.edu.ptit.npoj.security.JudgePrincipal(UUID.randomUUID(), "B23DCCN001",
                "hash", "Session Test", vn.edu.ptit.npoj.domain.user.UserRole.USER,
                vn.edu.ptit.npoj.domain.user.UserStatus.ACTIVE);
        var context = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        context.setAuthentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(principal, null, principal.getAuthorities()));
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        writer.save(session);

        var restored = reader.findById(session.getId());
        assertThat(restored).isNotNull();
        assertThat(restored.getMaxInactiveInterval()).isEqualTo(java.time.Duration.ofDays(30));
        org.springframework.security.core.context.SecurityContext restoredContext =
                restored.getAttribute("SPRING_SECURITY_CONTEXT");
        assertThat(restoredContext.getAuthentication().getPrincipal()).isEqualTo(principal);
        reader.deleteById(session.getId());
        assertThat(writer.findById(session.getId())).isNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION_ATTRIBUTES WHERE SESSION_PRIMARY_ID "
                + "NOT IN (SELECT PRIMARY_ID FROM SPRING_SESSION)", Integer.class)).isZero();
    }

    @Test
    void supportsQuestionCatalogAndAtomicAttemptLifecycle() {
        var dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()
        );
        var jdbc = new NamedParameterJdbcTemplate(dataSource);
        var questionImports = new JdbcQuestionImportRepository(jdbc);
        var catalog = new JdbcQuestionCatalogRepository(jdbc);
        var attempts = new JdbcAttemptRepository(jdbc);
        var networkAttempts = new JdbcNetworkAttemptRepository(jdbc);
        var now = Instant.parse("2026-11-30T10:00:00Z");

        var source = new QuestionSource(
                UUID.randomUUID(),
                999_001,
                "SYNTHETIC-INTEGRATION",
                "Synthetic integration question",
                "<p>Test-only statement</p>",
                ProtocolType.TCP_DATA,
                "EASY",
                "DRAFT",
                false,
                "{\"fixture\":true}",
                "a".repeat(64)
        );
        var questionId = questionImports.insertQuestion(source, now);
        var questionVersionId = questionImports.insertVersion(questionId, 1, source, now);
        questionImports.setCurrentVersion(questionId, questionVersionId, now);

        var page = catalog.search("integration", "TCP", ProtocolType.TCP_DATA, "EASY", 0, 20);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(catalog.search("test-only", null, null, null, 0, 20).totalElements())
                .isEqualTo(1);
        assertThat(catalog.findPublicByAlias(source.alias())).isPresent();

        var userId = UUID.randomUUID();
        jdbc.update(
                """
                INSERT INTO app_user (
                    id, student_code, password_hash, display_name, role, status,
                    created_at, updated_at
                ) VALUES (
                    :id, :studentCode, :passwordHash, :displayName, 'USER', 'ACTIVE',
                    :now, :now
                )
                """,
                Map.of(
                        "id", userId,
                        "studentCode", "B21DCCN999",
                        "passwordHash", "test-only-hash",
                        "displayName", "Synthetic User",
                        "now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC)
                )
        );

        var exams = new JdbcExamRepository(jdbc);
        var templateId = exams.createTemplate(
                "RANDOM-INTEGRATION", "Random integration", 3600,
                "AFTER_FINISH", now
        );
        var randomFilter = new ExamQuestionRandomFilter("TCP", "TCP_DATA");
        assertThat(exams.addTemplateRandomSlots(
                templateId, List.of(randomFilter), 10
        )).isEqualTo(1);
        assertThat(exams.findTemplateRandomSlots(templateId))
                .singleElement()
                .satisfies(slot -> {
                    assertThat(slot.position()).isEqualTo(1);
                    assertThat(slot.filter()).isEqualTo(randomFilter);
                    assertThat(slot.points()).isEqualTo(10);
                });
        String randomAlias = exams.findRandomQuestionAlias(randomFilter, Set.of())
                .orElseThrow();
        assertThat(randomAlias).isEqualTo(source.alias());
        assertThat(exams.findActiveTemplate(templateId).orElseThrow().questionCount())
                .isEqualTo(1);
        var examSessionId = exams.createSession(
                templateId, userId, now, now.plusSeconds(3600)
        );
        assertThat(exams.addSessionQuestions(
                examSessionId,
                List.of(new ExamSessionQuestionSelection(1, randomAlias, 10))
        )).isEqualTo(1);
        assertThat(exams.findAccessTargets(
                examSessionId, userId, now
        )).singleElement().satisfies(target -> {
            assertThat(target.position()).isEqualTo(1);
            assertThat(target.questionAlias()).isEqualTo(source.alias());
        });
        assertThat(exams.findSession(examSessionId, userId, now))
                .get()
                .satisfies(session -> assertThat(session.items())
                        .singleElement()
                        .satisfies(item -> assertThat(item.statementHtml())
                                .isEqualTo("<p>Test-only statement</p>")));

        jdbc.update(
                """
                INSERT INTO question_access (
                    id, user_id, question_version_id, scope_type, scope_key,
                    qcode, qcode_hash, created_at
                ) VALUES (
                    :id, :userId, :questionVersionId, 'PRACTICE', 'PRACTICE',
                    'Ab3dE7xY', :qCodeHash, :now
                )
                """,
                Map.of(
                        "id", UUID.randomUUID(),
                        "userId", userId,
                        "questionVersionId", questionVersionId,
                        "qCodeHash", "b".repeat(64),
                        "now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC)
                )
        );

        var activeAttempt = attempt(
                userId,
                questionVersionId,
                "b".repeat(64),
                now,
                now.plusSeconds(600)
        );
        attempts.create(activeAttempt);
        var claimed = attempts.claimByStudentCodeAndQCodeHash(
                "B21DCCN999", activeAttempt.runtimeQCodeHash(), now
        ).orElseThrow();
        assertThat(attempts.claimByStudentCodeAndQCodeHash(
                "B21DCCN999", activeAttempt.runtimeQCodeHash(), now
        )).isEmpty();
        assertThat(networkAttempts.storeChallenge(
                activeAttempt.id(),
                claimed.version(),
                "ReqId999",
                new GeneratedChallenge("1,2,3", "6"),
                now
        )).isTrue();
        assertThat(networkAttempts.findReusableChallenge(
                "B21DCCN999",
                activeAttempt.runtimeQCodeHash(),
                ProtocolType.TCP_DATA,
                now
        )).get().extracting("requestId", "payload").containsExactly("ReqId999", "1,2,3");
        var awaiting = networkAttempts.findAwaitingById(activeAttempt.id()).orElseThrow();
        assertThat(networkAttempts.close(
                activeAttempt.id(), awaiting.version(), "6", Verdict.ACCEPTED, null, now
        )).isTrue();
        assertThat(networkAttempts.close(
                activeAttempt.id(), awaiting.version(), "7", Verdict.WRONG_ANSWER, null, now
        )).isFalse();
        assertThat(attempts.findPracticeCommunications(
                userId, source.alias(), 20
        )).singleElement().satisfies(communication -> {
            assertThat(communication.input()).isEqualTo("1,2,3");
            assertThat(communication.expected()).isEqualTo("6");
            assertThat(communication.submitted()).isEqualTo("6");
            assertThat(communication.verdict()).isEqualTo(Verdict.ACCEPTED);
        });
        assertThat(attempts.findAcceptedPracticeQuestionAliases(
                userId, java.util.List.of(source.alias(), "NOT-ACCEPTED")
        )).containsExactly(source.alias());
        assertThat(attempts.findAttemptedPracticeQuestionAliases(
                userId, java.util.List.of(source.alias(), "NOT-ATTEMPTED")
        )).containsExactly(source.alias());

        var overdueAttempt = attempt(
                userId,
                questionVersionId,
                "c".repeat(64),
                now.minusSeconds(120),
                now.minusSeconds(60)
        );
        attempts.create(overdueAttempt);
        assertThat(attempts.expireOverdue(now)).contains(overdueAttempt.id());
        assertThat(attempts.findByIdAndUserId(overdueAttempt.id(), userId))
                .get()
                .extracting(Attempt::state, Attempt::verdict)
                .containsExactly(AttemptState.CLOSED, vn.edu.ptit.npoj.domain.attempt.Verdict.TIMEOUT);
    }

    private Attempt attempt(
            UUID userId,
            UUID questionVersionId,
            String qCodeHash,
            Instant startedAt,
            Instant deadlineAt
    ) {
        return new Attempt(
                UUID.randomUUID(),
                userId,
                questionVersionId,
                qCodeHash,
                AttemptState.TOKEN_ISSUED,
                null,
                42L,
                startedAt,
                startedAt,
                deadlineAt,
                null,
                0
        );
    }
}

