package vn.edu.ptit.npoj.security;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseCookie;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.config.LoginMonitorProperties;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.Stored;
import vn.edu.ptit.npoj.domain.login.LoginSessionRepository;

@Component
@ConditionalOnProperty(name = "app.login-monitor.enabled", havingValue = "true", matchIfMissing = true)
public class LoginSessionTracker {
    static final String DEVICE_COOKIE = "NPOJ_DEVICE";
    private final LoginSessionRepository repository;
    private final LoginMonitorProperties properties;
    private final Clock clock;
    private final LoginClientInfo clientInfo;
    private final boolean secureCookie;
    public LoginSessionTracker(LoginSessionRepository repository, LoginMonitorProperties properties, Clock clock,
            @Value("${server.servlet.session.cookie.secure:false}") boolean secureCookie) {
        this.repository = repository; this.properties = properties; this.clock = clock;
        this.clientInfo = new LoginClientInfo(properties); this.secureCookie = secureCookie;
    }

    public void authenticated(HttpServletRequest request, HttpServletResponse response, JudgePrincipal principal) {
        HttpSession previous = request.getSession(false);
        if (previous != null) {
            repository.end(previous.getId(), clock.millis(), "REPLACED", null);
            request.changeSessionId(); // prevent fixation and leave an audit trail for re-login in the same browser
        }
        var session = request.getSession(true);
        UUID device = device(request, response, session);
        long now = clock.millis(); String ip = clientInfo.ip(request), ua = LoginClientInfo.clean(request.getHeader("User-Agent"), 512);
        repository.insert(new Stored(UUID.randomUUID(), principal.userId(), session.getId(), device, now, now, now,
                expiry(session, now), ip, ip, ua, LoginClientInfo.label(ua), true, null));
    }

    /** False means a persisted revocation/end marker has invalidated this authenticated session. */
    public boolean observe(HttpServletRequest request, HttpServletResponse response, JudgePrincipal principal) {
        var session = request.getSession(false);
        if (session == null) return true;
        var existing = repository.findSession(session.getId());
        if (existing.isPresent() && (existing.get().endedAt() != null || !existing.get().userId().equals(principal.userId()))) return false;
        long now = clock.millis(); String ip = clientInfo.ip(request), ua = LoginClientInfo.clean(request.getHeader("User-Agent"), 512);
        UUID device = existing.map(Stored::deviceId).orElse(null);
        if (device == null) device = device(request, response, session);
        if (existing.isEmpty()) {
            try { repository.insert(new Stored(UUID.randomUUID(), principal.userId(), session.getId(), device, session.getCreationTime(), now,
                    now, expiry(session, now), ip, ip, ua, LoginClientInfo.label(ua), true, null)); }
            catch (DuplicateKeyException concurrentRequest) {
                var stored = repository.findSession(session.getId()).orElseThrow(() -> concurrentRequest);
                return stored.endedAt() == null && stored.userId().equals(principal.userId());
            }
        } else {
            var stored = existing.get();
            if (!stored.metadataKnown() || now - stored.lastSeenAt() >= properties.updateInterval().toMillis()
                    || !stored.lastIp().equals(ip) || !stored.userAgent().equals(ua)) {
                repository.observe(session.getId(), device, now, expiry(session, now), ip, ua, LoginClientInfo.label(ua));
            }
        }
        return true;
    }
    public void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) repository.end(session.getId(), clock.millis(), "LOGOUT", null);
    }
    private long expiry(HttpSession session, long now) {
        return session.getMaxInactiveInterval() < 0 ? Long.MAX_VALUE : now + session.getMaxInactiveInterval() * 1000L;
    }
    private UUID device(HttpServletRequest request, HttpServletResponse response, HttpSession session) {
        UUID id = null;
        if (request.getCookies() != null) for (Cookie cookie : request.getCookies()) if (DEVICE_COOKIE.equals(cookie.getName())) {
            try { id = UUID.fromString(cookie.getValue()); } catch (IllegalArgumentException ignored) { }
        }
        if (id == null && session.getAttribute("NPOJ_DEVICE_ID") instanceof String saved) {
            try { id = UUID.fromString(saved); } catch (IllegalArgumentException ignored) { }
        }
        if (id == null) id = UUID.randomUUID();
        session.setAttribute("NPOJ_DEVICE_ID", id.toString());
        long seconds = session.getMaxInactiveInterval();
        response.addHeader("Set-Cookie", ResponseCookie.from(DEVICE_COOKIE, id.toString()).httpOnly(true)
                .secure(secureCookie || request.isSecure()).sameSite("Strict").path("/")
                .maxAge(seconds > 0 ? Duration.ofSeconds(seconds) : Duration.ofDays(30)).build().toString());
        return id;
    }
    @Scheduled(fixedDelayString = "${app.login-monitor.cleanup-interval:1h}", initialDelayString = "${app.login-monitor.cleanup-interval:1h}")
    public void cleanup() { repository.cleanup(clock.millis(), clock.millis() - properties.historyRetention().toMillis()); }
}
