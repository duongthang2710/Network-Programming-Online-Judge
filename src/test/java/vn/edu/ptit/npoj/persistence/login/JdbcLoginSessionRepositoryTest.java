package vn.edu.ptit.npoj.persistence.login;

import static org.assertj.core.api.Assertions.*;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import tools.jackson.databind.json.JsonMapper;

class JdbcLoginSessionRepositoryTest {
    @Test void backfillsExistingSessionsWithoutLoggingThemOutAndUsesTheAuthoritativeSessionActivity() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:login-repository-" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(source); long now = System.currentTimeMillis(); UUID user = UUID.randomUUID();
        try {
            jdbc.execute("CREATE TABLE app_user (id UUID PRIMARY KEY, student_code VARCHAR(32), display_name VARCHAR(120), role VARCHAR(16), status VARCHAR(16))");
            jdbc.update("INSERT INTO app_user VALUES (?, 'USER001', 'Test User', 'USER', 'ACTIVE')", user);
            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V9__persist_http_sessions.sql")).execute(source);
            String token = UUID.randomUUID().toString(); long expiry = now + Duration.ofDays(30).toMillis();
            jdbc.update("INSERT INTO spring_session VALUES (?, ?, ?, ?, ?, ?, ?)", UUID.randomUUID().toString(), token,
                    now - 5000, now, 2592000, expiry, "USER001");
            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V12__monitor_login_sessions.sql")).execute(source);
            var repository = new JdbcLoginSessionRepository(new NamedParameterJdbcTemplate(source));
            var original = repository.findSession(token).orElseThrow();
            assertThat(original.metadataKnown()).isFalse();
            assertThat(repository.accounts("", false, 0, 25, now, 900000).content()).singleElement().satisfies(account -> {
                assertThat(account.activeSessions()).isEqualTo(1); assertThat(account.unknownBrowsers()).isEqualTo(1);
                assertThat(account.recentBrowsers()).isZero();
            });
            UUID device = UUID.randomUUID();
            repository.observe(token, device, now, expiry, "203.0.113.1", "Test browser", "Browser · OS");
            assertThat(repository.findSession(token).orElseThrow().id()).isEqualTo(original.id());
            assertThat(repository.accounts("user001", true, 0, 25, now, 900000).totalElements()).isZero();
            jdbc.update("UPDATE spring_session SET last_access_time = ?", now - 3600000);
            var retained = repository.accounts("", false, 0, 25, now, 900000).content().get(0);
            assertThat(retained.activeSessions()).isEqualTo(1);
            assertThat(retained.recentSessions()).isZero();
            assertThat(retained.recentBrowsers()).isZero();
            jdbc.update("UPDATE spring_session SET last_access_time = ?", now);
            jdbc.update("UPDATE account_login_session SET last_seen_at = ?", now - 3600000);
            var detail = repository.account(user, token, 0, 25, now, 900000).orElseThrow();
            assertThat(detail.account().recentBrowsers()).isEqualTo(1);
            assertThat(detail.sessions().content()).singleElement().satisfies(session -> {
                assertThat(session.current()).isTrue(); assertThat(session.state()).isEqualTo("ACTIVE");
                assertThat(session.lastSeenAt()).isEqualTo(Instant.ofEpochMilli(now));
            });
            assertThat(JsonMapper.builder().build().writeValueAsString(detail)).doesNotContain(token);
            repository.end(token, now, "REVOKED", user);
            assertThat(repository.account(user, token, 0, 25, now, 900000).orElseThrow().account().activeSessions()).isZero();
            assertThat(repository.findSession(token).orElseThrow().endedAt()).isEqualTo(now);
            repository.end(token, now + 1, "LOGOUT", null);
            assertThat(repository.account(user, token, 0, 25, now, 900000).orElseThrow().sessions().content().get(0).state()).isEqualTo("REVOKED");
            jdbc.update("UPDATE account_login_session SET ended_at = ?", now - Duration.ofDays(91).toMillis());
            repository.cleanup(now, now - Duration.ofDays(90).toMillis());
            assertThat(repository.findSession(token)).isPresent(); // keep revocation marker while a live session exists
            jdbc.update("DELETE FROM spring_session");
            repository.cleanup(now, now - Duration.ofDays(90).toMillis());
            assertThat(repository.findSession(token)).isEmpty();
        } finally { jdbc.execute("SHUTDOWN"); }
    }
}
