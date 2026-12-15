package vn.edu.ptit.npoj.application.login;

import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.config.LoginMonitorProperties;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.*;
import vn.edu.ptit.npoj.domain.login.LoginSessionRepository;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class AdminLoginSessionService {
    private final LoginSessionRepository repository;
    private final SessionRepository<? extends Session> sessions;
    private final LoginMonitorProperties properties;
    private final Clock clock;
    public AdminLoginSessionService(LoginSessionRepository repository, SessionRepository<? extends Session> sessions,
            LoginMonitorProperties properties, Clock clock) { this.repository = repository; this.sessions = sessions; this.properties = properties; this.clock = clock; }
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<Account> accounts(String keyword, boolean multiple, int page, int size) {
        validate(page, size); String search = keyword == null ? "" : keyword.trim();
        if (search.length() > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LOGIN_FILTER", "Keyword is too long");
        return repository.accounts(search.toLowerCase(java.util.Locale.ROOT), multiple, page, size, clock.millis(), properties.recentWindow().toMillis());
    }
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AccountDetail account(UUID user, String currentSid, int page, int size) {
        validate(page, size);
        return repository.account(user, currentSid, page, size, clock.millis(), properties.recentWindow().toMillis())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Account not found"));
    }
    @Transactional
    public void revoke(UUID id, UUID actor) {
        var session = repository.findByPublicId(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LOGIN_SESSION_NOT_FOUND", "Login session not found"));
        repository.end(session.sessionId(), clock.millis(), "REVOKED", actor);
        sessions.deleteById(session.sessionId());
    }
    @Transactional
    public int revokeAll(UUID user, UUID actor) {
        if (!repository.userExists(user)) throw new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Account not found");
        var active = repository.activeUserSessions(user, clock.millis());
        for (var session : active) { repository.end(session.sessionId(), clock.millis(), "REVOKED", actor); sessions.deleteById(session.sessionId()); }
        return active.size();
    }
    private void validate(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LOGIN_PAGE", "Invalid pagination");
    }
}
