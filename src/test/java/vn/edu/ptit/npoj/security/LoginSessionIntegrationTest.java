package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.net.*;
import java.net.http.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.NetworkProgrammingOnlineJudgeApplication;
import vn.edu.ptit.npoj.domain.user.*;

class LoginSessionIntegrationTest {
    private static final UUID STUDENT = UUID.randomUUID(), ADMIN = UUID.randomUUID();
    private static final String PASSWORD = "login-monitor-test-password";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String CHROME = "Mozilla/5.0 (Windows NT 10.0) Chrome/130.0 Safari/537.36";
    private static final String FIREFOX = "Mozilla/5.0 (Linux) Firefox/130.0";

    @Test
    void tracksTwoBrowsersWithoutExposingTokensSurvivesRestartAndRevokesIndividualAndAllSessions() throws Exception {
        String db = "jdbc:h2:mem:login-monitor-" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        var source = new DriverManagerDataSource(db, "sa", ""); var jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE app_user (id UUID PRIMARY KEY, student_code VARCHAR(32), display_name VARCHAR(120), role VARCHAR(16), status VARCHAR(16))");
        jdbc.update("INSERT INTO app_user VALUES (?, 'B23DCCN001', 'Student', 'USER', 'ACTIVE')", STUDENT);
        jdbc.update("INSERT INTO app_user VALUES (?, 'ADMIN001', 'Admin', 'ADMIN', 'ACTIVE')", ADMIN);
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V9__persist_http_sessions.sql"),
                new ClassPathResource("db/migration/V12__monitor_login_sessions.sql")).execute(source);
        var first = new Browser(CHROME); var second = new Browser(FIREFOX); var admin = new Browser(CHROME);
        try {
            try (var app = start(db)) {
                String base = base(app);
                assertThat(first.login(base, "B23DCCN001").statusCode()).isEqualTo(200);
                assertThat(second.login(base, "B23DCCN001").statusCode()).isEqualTo(200);
                assertThat(admin.login(base, "ADMIN001").statusCode()).isEqualTo(200);
                assertThat(first.get(base, "/api/v1/admin/login-sessions").statusCode()).isEqualTo(403);
                assertThat(first.cookies.getCookieStore().getCookies()).anySatisfy(cookie -> {
                    assertThat(cookie.getName()).isEqualTo("NPOJ_DEVICE"); assertThat(cookie.isHttpOnly()).isTrue();
                    assertThat(cookie.getMaxAge()).isEqualTo(2592000);
                });
                var summary = JSON.readTree(admin.get(base, "/api/v1/admin/login-sessions?onlyMultiple=true").body());
                assertThat(summary.get("content").size()).isEqualTo(1);
                var row = summary.get("content").get(0);
                assertThat(row.get("activeSessions").asInt()).isEqualTo(2);
                assertThat(row.get("recentBrowsers").asInt()).isEqualTo(2);
                assertThat(row.get("distinctIps").asInt()).isEqualTo(1); // two browsers can share an IP
                var detail = admin.get(base, "/api/v1/admin/login-sessions/users/" + STUDENT);
                for (String token : jdbc.queryForList("SELECT session_id FROM spring_session", String.class)) assertThat(detail.body()).doesNotContain(token);
                assertThat(detail.body()).doesNotContain("passwordHash", "sessionId", "session_id");
                assertThat(JSON.readTree(detail.body()).get("sessions").get("content").size()).isEqualTo(2);
                assertThat(second.delete(base, "/api/v1/auth/logout", "POST").statusCode()).isEqualTo(204);
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM account_login_session WHERE end_reason = 'LOGOUT'", Integer.class)).isEqualTo(1);
            }
            try (var app = start(db)) {
                String base = base(app);
                assertThat(first.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(200);
                assertThat(admin.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(200);
                var detail = JSON.readTree(admin.get(base, "/api/v1/admin/login-sessions/users/" + STUDENT).body());
                assertThat(detail.get("account").get("activeSessions").asInt()).isEqualTo(1);
                JsonNode active = null;
                for (var session : detail.get("sessions").get("content")) if (session.get("state").asString().equals("ACTIVE")) active = session;
                assertThat(active).isNotNull();
                assertThat(admin.delete(base, "/api/v1/admin/login-sessions/" + active.get("id").asString(), "DELETE").statusCode()).isEqualTo(204);
                assertThat(first.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(401);
                assertThat(jdbc.queryForObject("SELECT ended_by FROM account_login_session WHERE id = ?", UUID.class,
                        UUID.fromString(active.get("id").asString()))).isEqualTo(ADMIN);
                assertThat(admin.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(200);

                assertThat(first.login(base, "B23DCCN001").statusCode()).isEqualTo(200);
                String oldCookie = first.sessionCookie();
                assertThat(first.login(base, "B23DCCN001").statusCode()).isEqualTo(200);
                assertThat(first.sessionCookie()).isNotEqualTo(oldCookie);
                assertThat(second.login(base, "B23DCCN001").statusCode()).isEqualTo(200);
                var beforeBulk = JSON.readTree(admin.get(base, "/api/v1/admin/login-sessions/users/" + STUDENT).body());
                assertThat(beforeBulk.get("account").get("activeSessions").asInt()).isEqualTo(2);
                assertThat(beforeBulk.get("account").get("activeBrowsers").asInt()).isEqualTo(2);
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM account_login_session WHERE end_reason = 'REPLACED'", Integer.class)).isEqualTo(1);
                var revoked = admin.delete(base, "/api/v1/admin/login-sessions/users/" + STUDENT, "DELETE");
                assertThat(revoked.statusCode()).isEqualTo(200);
                assertThat(JSON.readTree(revoked.body()).get("revoked").asInt()).isEqualTo(2);
                assertThat(first.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(401);
                assertThat(second.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(401);
                assertThat(admin.get(base, "/api/v1/auth/me").statusCode()).isEqualTo(200);
            }
        } finally { first.client.close(); second.client.close(); admin.client.close(); jdbc.execute("SHUTDOWN"); }
    }

    private ConfigurableApplicationContext start(String db) {
        return new SpringApplicationBuilder(NetworkProgrammingOnlineJudgeApplication.class, Accounts.class).run(
                "--spring.config.location=file:src/main/resources/application.yml", "--server.port=0", "--spring.datasource.url=" + db,
                "--spring.datasource.username=sa", "--spring.datasource.password=", "--spring.flyway.enabled=false",
                "--spring.session.jdbc.initialize-schema=never", "--server.servlet.session.cookie.secure=false", "--app.login-monitor.enabled=true",
                "--app.network.enabled=false", "--app.grpc.enabled=false", "--app.rate-limit.enabled=false",
                "--app.question-bank.required=false", "--app.question-bank.import-on-startup=false", "--app.question-coverage.required=false",
                "--app.question-coverage.load-on-startup=false", "--app.question-coverage.bootstrap-on-startup=false");
    }
    private String base(ConfigurableApplicationContext app) { return "http://localhost:" + ((ServletWebServerApplicationContext) app).getWebServer().getPort(); }
    private static final class Browser {
        final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build(); final String ua;
        Browser(String ua) { this.ua = ua; }
        HttpResponse<String> get(String base, String path) throws Exception { return client.send(request(base, path).GET().build(), HttpResponse.BodyHandlers.ofString()); }
        HttpResponse<String> login(String base, String code) throws Exception {
            return client.send(request(base, "/api/v1/auth/login").header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"studentCode\":\"" + code + "\",\"password\":\"" + PASSWORD + "\"}"))
                    .build(), HttpResponse.BodyHandlers.ofString());
        }
        HttpResponse<String> delete(String base, String path, String method) throws Exception {
            var csrf = JSON.readTree(get(base, "/api/v1/auth/csrf").body());
            return client.send(request(base, path).header(csrf.get("headerName").asString(), csrf.get("token").asString())
                    .method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        }
        HttpRequest.Builder request(String base, String path) { return HttpRequest.newBuilder(URI.create(base + path)).header("User-Agent", ua); }
        String sessionCookie() { return cookies.getCookieStore().getCookies().stream().filter(cookie -> cookie.getName().equals("SESSION")).findFirst().orElseThrow().getValue(); }
    }
    @TestConfiguration(proxyBeanMethods = false)
    static class Accounts {
        @Bean @Primary UserAccountRepository loginTestAccounts() {
            var repository = mock(UserAccountRepository.class);
            for (boolean admin : List.of(false, true)) {
                var account = new UserAccount(admin ? ADMIN : STUDENT, admin ? "ADMIN001" : "B23DCCN001",
                        new BCryptPasswordEncoder().encode(PASSWORD), admin ? "Admin" : "Student", admin ? UserRole.ADMIN : UserRole.USER,
                        UserStatus.ACTIVE, Instant.EPOCH, Instant.EPOCH);
                when(repository.findById(account.id())).thenReturn(Optional.of(account));
                when(repository.findByStudentCode(account.studentCode())).thenReturn(Optional.of(account));
            }
            return repository;
        }
    }
}
