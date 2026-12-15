package vn.edu.ptit.npoj.persistence.login;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.npoj.domain.login.LoginSessionModels.*;
import vn.edu.ptit.npoj.domain.login.LoginSessionRepository;

@Repository
public class JdbcLoginSessionRepository implements LoginSessionRepository {
    private static final String LIVE = """
            WITH observed AS (
                SELECT m.*, COALESCE(s.last_access_time, m.last_seen_at) AS effective_seen,
                       COALESCE(s.expiry_time, m.expires_at) AS effective_expiry,
                       CASE WHEN m.ended_at IS NOT NULL THEN m.end_reason
                            WHEN u.status <> 'ACTIVE' THEN 'ACCOUNT_DISABLED'
                            WHEN s.session_id IS NOT NULL AND s.expiry_time > :now THEN 'ACTIVE'
                            WHEN COALESCE(s.expiry_time, m.expires_at) <= :now THEN 'EXPIRED'
                            ELSE 'SESSION_ENDED' END AS session_state
                FROM account_login_session m JOIN app_user u ON u.id = m.user_id
                LEFT JOIN spring_session s ON s.session_id = m.session_id
            ), account_stats AS (
                SELECT user_id, COUNT(*) FILTER (WHERE session_state = 'ACTIVE') AS active_sessions,
                       COUNT(*) FILTER (WHERE session_state = 'ACTIVE' AND effective_seen >= :recent) AS recent_sessions,
                       COUNT(DISTINCT device_id) FILTER (WHERE session_state = 'ACTIVE' AND metadata_known) AS active_browsers,
                       COUNT(DISTINCT device_id) FILTER (WHERE session_state = 'ACTIVE' AND metadata_known AND effective_seen >= :recent) AS recent_browsers,
                       COUNT(*) FILTER (WHERE session_state = 'ACTIVE' AND NOT metadata_known) AS unknown_browsers,
                       COUNT(DISTINCT NULLIF(last_ip, '')) FILTER (WHERE session_state = 'ACTIVE') AS distinct_ips,
                       MAX(login_at) AS last_login, MAX(effective_seen) AS last_seen
                FROM observed GROUP BY user_id
            )
            """;
    private static final String ACCOUNTS = """
            SELECT u.id AS user_id, u.student_code, u.display_name, u.role, u.status,
                   COALESCE(st.active_sessions, 0) AS active_sessions, COALESCE(st.recent_sessions, 0) AS recent_sessions,
                   COALESCE(st.active_browsers, 0) AS active_browsers, COALESCE(st.recent_browsers, 0) AS recent_browsers,
                   COALESCE(st.unknown_browsers, 0) AS unknown_browsers, COALESCE(st.distinct_ips, 0) AS distinct_ips,
                   st.last_login, st.last_seen
            FROM app_user u LEFT JOIN account_stats st ON st.user_id = u.id
            """;
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcLoginSessionRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override public Optional<Stored> findSession(String sessionId) {
        return jdbc.query("SELECT * FROM account_login_session WHERE session_id = :sid", Map.of("sid", sessionId),
                rs -> rs.next() ? Optional.of(stored(rs)) : Optional.empty());
    }
    @Override public Optional<Stored> findByPublicId(UUID id) {
        return jdbc.query("SELECT * FROM account_login_session WHERE id = :id", Map.of("id", id),
                rs -> rs.next() ? Optional.of(stored(rs)) : Optional.empty());
    }
    @Override public void insert(Stored s) {
        jdbc.update("""
                INSERT INTO account_login_session
                  (id, user_id, session_id, device_id, login_at, observed_at, last_seen_at, expires_at,
                   first_ip, last_ip, user_agent, client_label, metadata_known)
                VALUES (:id, :user, :sid, :device, :login, :observed, :seen, :expiry, :first, :last, :ua, :label, TRUE)
                """, Map.ofEntries(Map.entry("id", s.id()), Map.entry("user", s.userId()), Map.entry("sid", s.sessionId()),
                Map.entry("device", s.deviceId()), Map.entry("login", s.loginAt()), Map.entry("observed", s.observedAt()),
                Map.entry("seen", s.lastSeenAt()), Map.entry("expiry", s.expiresAt()), Map.entry("first", s.firstIp()),
                Map.entry("last", s.lastIp()), Map.entry("ua", s.userAgent()), Map.entry("label", s.clientLabel())));
    }
    @Override public void observe(String sid, UUID device, long now, long expiry, String ip, String ua, String label) {
        jdbc.update("""
                UPDATE account_login_session SET device_id = COALESCE(device_id, :device),
                    observed_at = CASE WHEN metadata_known THEN observed_at ELSE :now END,
                    first_ip = CASE WHEN first_ip = '' THEN :ip ELSE first_ip END,
                    last_seen_at = :now, expires_at = :expiry, last_ip = :ip, user_agent = :ua,
                    client_label = :label, metadata_known = TRUE
                WHERE session_id = :sid AND ended_at IS NULL
                """, Map.of("sid", sid, "device", device, "now", now, "expiry", expiry, "ip", ip, "ua", ua, "label", label));
    }
    @Override public void end(String sid, long now, String reason, UUID actor) {
        var params = new HashMap<String, Object>(); params.put("sid", sid); params.put("now", now); params.put("reason", reason); params.put("actor", actor);
        jdbc.update("UPDATE account_login_session SET ended_at = :now, end_reason = :reason, ended_by = :actor WHERE session_id = :sid AND ended_at IS NULL", params);
    }
    @Override public Page<Account> accounts(String keyword, boolean onlyMultiple, int page, int size, long now, long recentWindow) {
        var params = params(now, recentWindow, page, size); params.put("keyword", "%" + keyword + "%");
        String where = " WHERE (LOWER(u.student_code) LIKE :keyword OR LOWER(u.display_name) LIKE :keyword) "
                + (onlyMultiple ? " AND COALESCE(st.active_sessions, 0) > 1 " : "");
        long count = jdbc.queryForObject(LIVE + " SELECT COUNT(*) FROM app_user u LEFT JOIN account_stats st ON st.user_id = u.id " + where, params, Long.class);
        var rows = jdbc.query(LIVE + ACCOUNTS + where + " ORDER BY COALESCE(st.recent_browsers, 0) DESC, COALESCE(st.active_sessions, 0) DESC, st.last_seen DESC NULLS LAST, u.student_code LIMIT :limit OFFSET :offset",
                params, (rs, row) -> accountRow(rs));
        return new Page<>(rows, page, size, count, recentWindow / 1000);
    }
    @Override public Optional<AccountDetail> account(UUID user, String currentSid, int page, int size, long now, long recentWindow) {
        var params = params(now, recentWindow, page, size); params.put("user", user); params.put("current", currentSid == null ? "" : currentSid);
        var accounts = jdbc.query(LIVE + ACCOUNTS + " WHERE u.id = :user", params, (rs, row) -> accountRow(rs));
        if (accounts.isEmpty()) return Optional.empty();
        long count = jdbc.queryForObject("SELECT COUNT(*) FROM account_login_session WHERE user_id = :user", params, Long.class);
        var rows = jdbc.query(LIVE + " SELECT *, (session_id = :current) AS is_current FROM observed WHERE user_id = :user ORDER BY (session_state = 'ACTIVE') DESC, effective_seen DESC, id LIMIT :limit OFFSET :offset",
                params, (rs, row) -> {
                    UUID device = rs.getObject("device_id", UUID.class);
                    return new SessionView(rs.getObject("id", UUID.class), device == null ? "" : device.toString().substring(0, 8),
                            rs.getString("client_label"), rs.getString("user_agent"), rs.getString("first_ip"), rs.getString("last_ip"),
                            time(rs, "login_at"), time(rs, "observed_at"), time(rs, "effective_seen"), time(rs, "effective_expiry"),
                            rs.getString("session_state"), rs.getBoolean("metadata_known"), rs.getBoolean("is_current"), time(rs, "ended_at"), rs.getString("end_reason"));
                });
        return Optional.of(new AccountDetail(accounts.get(0), new Page<>(rows, page, size, count, recentWindow / 1000)));
    }
    @Override public List<Stored> activeUserSessions(UUID user, long now) {
        return jdbc.query("SELECT m.* FROM account_login_session m JOIN spring_session s ON s.session_id = m.session_id WHERE m.user_id = :user AND m.ended_at IS NULL AND s.expiry_time > :now",
                Map.of("user", user, "now", now), (rs, row) -> stored(rs));
    }
    @Override public boolean userExists(UUID user) { return jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE id = :user", Map.of("user", user), Long.class) > 0; }
    @Override public void cleanup(long now, long cutoff) {
        jdbc.update("""
                UPDATE account_login_session m SET ended_at = LEAST(expires_at, :now),
                    end_reason = CASE WHEN expires_at <= :now THEN 'EXPIRED' ELSE 'SESSION_ENDED' END
                WHERE ended_at IS NULL AND observed_at < :grace
                  AND NOT EXISTS (SELECT 1 FROM spring_session s WHERE s.session_id = m.session_id AND s.expiry_time > :now)
                """, Map.of("now", now, "grace", now - 120_000));
        jdbc.update("DELETE FROM account_login_session m WHERE COALESCE(ended_at, expires_at) < :cutoff AND NOT EXISTS (SELECT 1 FROM spring_session s WHERE s.session_id = m.session_id AND s.expiry_time > :now)",
                Map.of("cutoff", cutoff, "now", now));
    }
    private Map<String, Object> params(long now, long recent, int page, int size) {
        return new HashMap<>(Map.of("now", now, "recent", now - recent, "limit", size, "offset", (long) page * size));
    }
    private Account accountRow(ResultSet rs) throws SQLException {
        return new Account(rs.getObject("user_id", UUID.class), rs.getString("student_code"), rs.getString("display_name"), rs.getString("role"), rs.getString("status"),
                rs.getLong("active_sessions"), rs.getLong("recent_sessions"), rs.getLong("active_browsers"), rs.getLong("recent_browsers"),
                rs.getLong("unknown_browsers"), rs.getLong("distinct_ips"), time(rs, "last_login"), time(rs, "last_seen"));
    }
    private Stored stored(ResultSet rs) throws SQLException {
        return new Stored(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class), rs.getString("session_id"), rs.getObject("device_id", UUID.class),
                rs.getLong("login_at"), rs.getLong("observed_at"), rs.getLong("last_seen_at"), rs.getLong("expires_at"), rs.getString("first_ip"),
                rs.getString("last_ip"), rs.getString("user_agent"), rs.getString("client_label"), rs.getBoolean("metadata_known"), rs.getObject("ended_at", Long.class));
    }
    private Instant time(ResultSet rs, String column) throws SQLException { Long value = rs.getObject(column, Long.class); return value == null ? null : Instant.ofEpochMilli(value); }
}
