package vn.edu.ptit.npoj.domain.login;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.*;

public interface LoginSessionRepository {
    Optional<Stored> findSession(String sessionId);
    void insert(Stored session);
    void observe(String sessionId, UUID deviceId, long now, long expiry, String ip, String userAgent, String label);
    void end(String sessionId, long now, String reason, UUID actor);
    Page<Account> accounts(String keyword, boolean onlyMultiple, int page, int size, long now, long recentWindow);
    Optional<AccountDetail> account(UUID userId, String currentSessionId, int page, int size, long now, long recentWindow);
    Optional<Stored> findByPublicId(UUID id);
    List<Stored> activeUserSessions(UUID userId, long now);
    boolean userExists(UUID userId);
    void cleanup(long now, long historyCutoff);
}
