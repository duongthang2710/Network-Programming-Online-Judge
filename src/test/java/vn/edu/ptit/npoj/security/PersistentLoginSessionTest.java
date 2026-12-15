package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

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
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.NetworkProgrammingOnlineJudgeApplication;
import vn.edu.ptit.npoj.domain.user.*;

class PersistentLoginSessionTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String PASSWORD = "session-test-password";

    @Test
    void keepsAuthenticatedCookieAcrossRestartAndRevokesLogoutAndExpiredSessions() throws Exception {
        String dbUrl = "jdbc:h2:mem:session-" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        var dataSource = new DriverManagerDataSource(dbUrl, "sa", "");
        // Execute the same migration as production, not a separate test-only schema.
        new ResourceDatabasePopulator(new ClassPathResource(
                "db/migration/V9__persist_http_sessions.sql")).execute(dataSource);
        var jdbc = new JdbcTemplate(dataSource);
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        var client = HttpClient.newBuilder().cookieHandler(cookies).build();
        String sessionCookie;

        try (var app = start(dbUrl)) {
            String base = baseUrl(app);
            var login = login(client, base);
            assertThat(login.statusCode()).isEqualTo(200);
            assertThat(login.headers().allValues("set-cookie")).anySatisfy(cookie ->
                    assertThat(cookie).contains("SESSION=", "Max-Age=2592000", "HttpOnly", "SameSite=Strict"));
            sessionCookie = cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> cookie.getName().equals("SESSION")).findFirst().orElseThrow().getValue();
            assertThat(send(client, base, "/api/v1/auth/me").statusCode()).isEqualTo(200);
            assertThat(jdbc.queryForObject("SELECT MAX_INACTIVE_INTERVAL FROM SPRING_SESSION", Integer.class))
                    .isEqualTo(30 * 24 * 60 * 60);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION_ATTRIBUTES", Integer.class))
                    .isGreaterThan(0);
        }

        // A brand-new application context and servlet container read the stored SecurityContext.
        try (var app = start(dbUrl)) {
            String base = baseUrl(app);
            var me = send(client, base, "/api/v1/auth/me");
            assertThat(me.statusCode()).isEqualTo(200);
            assertThat(me.body()).contains("B23DCCN001");
            var csrf = JsonMapper.builder().build().readTree(send(client, base, "/api/v1/auth/csrf").body());
            var logout = client.send(HttpRequest.newBuilder(URI.create(base + "/api/v1/auth/logout"))
                    .header(csrf.get("headerName").asString(), csrf.get("token").asString())
                    .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logout.statusCode()).isEqualTo(204);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION", Integer.class)).isZero();
            var replay = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(base + "/api/v1/auth/me"))
                    .header("Cookie", "SESSION=" + sessionCookie).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertThat(replay.statusCode()).isEqualTo(401);

            assertThat(login(client, base).statusCode()).isEqualTo(200);
            jdbc.update("UPDATE SPRING_SESSION SET LAST_ACCESS_TIME = ?, EXPIRY_TIME = ?",
                    Instant.now().minusSeconds(31L * 24 * 60 * 60).toEpochMilli(),
                    Instant.now().minusSeconds(24 * 60 * 60).toEpochMilli());
            assertThat(send(client, base, "/api/v1/auth/me").statusCode()).isEqualTo(401);
        } finally {
            jdbc.execute("SHUTDOWN");
        }
    }

    private ConfigurableApplicationContext start(String dbUrl) {
        return new SpringApplicationBuilder(NetworkProgrammingOnlineJudgeApplication.class, Accounts.class)
                .run("--spring.config.location=file:src/main/resources/application.yml", "--server.port=0",
                        "--spring.datasource.url=" + dbUrl, "--spring.datasource.username=sa",
                        "--spring.datasource.password=", "--spring.flyway.enabled=false",
                        "--spring.session.jdbc.initialize-schema=never", "--server.servlet.session.cookie.secure=false",
                        "--app.login-monitor.enabled=false",
                        "--app.network.enabled=false", "--app.grpc.enabled=false", "--app.rate-limit.enabled=false",
                        "--app.question-bank.required=false", "--app.question-bank.import-on-startup=false",
                        "--app.question-coverage.required=false", "--app.question-coverage.load-on-startup=false",
                        "--app.question-coverage.bootstrap-on-startup=false");
    }

    private String baseUrl(ConfigurableApplicationContext app) {
        return "http://localhost:" + ((ServletWebServerApplicationContext) app).getWebServer().getPort();
    }

    private HttpResponse<String> send(HttpClient client, String base, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> login(HttpClient client, String base) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + "/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"studentCode\":\"B23DCCN001\",\"password\":\"" + PASSWORD + "\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Accounts {
        @Bean
        @Primary
        UserAccountRepository testAccounts() {
            var repository = mock(UserAccountRepository.class);
            var account = new UserAccount(USER_ID, "B23DCCN001", new BCryptPasswordEncoder().encode(PASSWORD),
                    "Session Test", UserRole.USER, UserStatus.ACTIVE, Instant.EPOCH, Instant.EPOCH);
            when(repository.findById(USER_ID)).thenReturn(Optional.of(account));
            when(repository.findByStudentCode("B23DCCN001")).thenReturn(Optional.of(account));
            return repository;
        }
    }
}
