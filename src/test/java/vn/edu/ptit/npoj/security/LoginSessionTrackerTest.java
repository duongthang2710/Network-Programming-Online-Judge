package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.*;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.config.LoginMonitorProperties;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.Stored;
import vn.edu.ptit.npoj.domain.login.LoginSessionRepository;
import vn.edu.ptit.npoj.domain.user.*;

class LoginSessionTrackerTest {
    private final LoginSessionRepository repository = mock(LoginSessionRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);
    private final LoginMonitorProperties properties = new LoginMonitorProperties(true, Duration.ofMinutes(15), Duration.ofMinutes(1),
            Duration.ofDays(90), List.of("127.0.0.0/8", "::1/128", "172.16.0.0/12"));
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void ignoresSpoofedProxyHeadersAndUsesOnlyOurProxysRealIp() {
        var resolver = new LoginClientInfo(properties);
        var request = new MockHttpServletRequest(); request.setRemoteAddr("203.0.113.20");
        request.addHeader("X-Real-IP", "8.8.8.8"); request.addHeader("X-Forwarded-For", "8.8.8.8");
        assertThat(resolver.ip(request)).isEqualTo("203.0.113.20");
        request.setRemoteAddr("172.20.0.2"); request.removeHeader("X-Real-IP"); request.addHeader("X-Real-IP", "203.0.113.50");
        var wrapper = new HttpServletRequestWrapper(request) { @Override public String getRemoteAddr() { return "8.8.8.8"; } };
        assertThat(resolver.ip(wrapper)).isEqualTo("203.0.113.50");
        request.removeHeader("X-Real-IP"); request.addHeader("X-Real-IP", "1.1.1.1,8.8.8.8");
        assertThat(resolver.ip(request)).isEqualTo("172.20.0.2");
    }
    @Test void createsAHostOnlyBrowserCookieAndKeepsTheConfiguredSessionLifetime() {
        var tracker = new LoginSessionTracker(repository, properties, clock, true);
        var request = new MockHttpServletRequest(); request.setRemoteAddr("203.0.113.20"); request.addHeader("User-Agent", "Mozilla Windows Chrome/130");
        var response = new MockHttpServletResponse();
        var session = request.getSession(); session.setMaxInactiveInterval(2592000);
        tracker.authenticated(request, response, principal());
        var captor = org.mockito.ArgumentCaptor.forClass(Stored.class); verify(repository).insert(captor.capture());
        var stored = captor.getValue();
        assertThat(stored.userId()).isEqualTo(principal().userId());
        assertThat(stored.expiresAt() - clock.millis()).isEqualTo(Duration.ofDays(30).toMillis());
        assertThat(stored.id().toString()).isNotEqualTo(stored.sessionId());
        assertThat(stored.clientLabel()).isEqualTo("Chrome · Windows");
        assertThat(response.getHeader("Set-Cookie")).contains("NPOJ_DEVICE=", "Secure", "HttpOnly", "SameSite=Strict", "Max-Age=2592000").doesNotContain("Domain=");
    }
    @Test void marksRevokedSessionsInvalidEvenIfTheServletSessionStillExists() throws Exception {
        var tracker = mock(LoginSessionTracker.class); var request = authenticatedRequest(); var response = new MockHttpServletResponse();
        when(tracker.observe(any(), any(), any())).thenReturn(false);
        var session = (MockHttpSession) request.getSession(); filter(tracker).doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(401); assertThat(response.getContentAsString()).contains("AUTHENTICATION_REQUIRED");
        assertThat(session.isInvalid()).isTrue();
    }
    @Test void aTemporaryMonitorFailureDoesNotDestroyTheAuthenticatedSession() throws Exception {
        var tracker = mock(LoginSessionTracker.class); var request = authenticatedRequest(); var response = new MockHttpServletResponse();
        when(tracker.observe(any(), any(), any())).thenThrow(new IllegalStateException("temporary database failure"));
        var session = (MockHttpSession) request.getSession(); filter(tracker).doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(503); assertThat(response.getContentAsString()).contains("LOGIN_STATUS_UNAVAILABLE");
        assertThat(session.isInvalid()).isFalse(); assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }
    private MockHttpServletRequest authenticatedRequest() {
        var principal = principal(); SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        var request = new MockHttpServletRequest("GET", "/api/v1/auth/me"); request.getSession(); return request;
    }
    private ActiveAccountFilter filter(LoginSessionTracker tracker) {
        var users = mock(UserAccountRepository.class);
        var user = new UserAccount(principal().userId(), "B23DCCN001", "hash", "Student", UserRole.USER, UserStatus.ACTIVE, Instant.EPOCH, Instant.EPOCH);
        when(users.findById(user.id())).thenReturn(Optional.of(user));
        var beans = new StaticListableBeanFactory(); beans.addBean("tracker", tracker);
        return new ActiveAccountFilter(users, new SecurityErrorWriter(JsonMapper.builder().build(), clock), beans.getBeanProvider(LoginSessionTracker.class));
    }
    private JudgePrincipal principal() { return new JudgePrincipal(UUID.fromString("00000000-0000-4000-8000-000000000001"), "B23DCCN001", "hash", "Student", UserRole.USER, UserStatus.ACTIVE); }
}
