CREATE TABLE account_login_session (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id),
    session_id VARCHAR(128) NOT NULL UNIQUE,
    device_id UUID,
    login_at BIGINT NOT NULL,
    observed_at BIGINT NOT NULL,
    last_seen_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    first_ip VARCHAR(64) NOT NULL DEFAULT '',
    last_ip VARCHAR(64) NOT NULL DEFAULT '',
    user_agent VARCHAR(512) NOT NULL DEFAULT '',
    client_label VARCHAR(120) NOT NULL DEFAULT 'Chưa ghi nhận',
    metadata_known BOOLEAN NOT NULL DEFAULT FALSE,
    ended_at BIGINT,
    end_reason VARCHAR(32),
    ended_by UUID REFERENCES app_user(id)
);

CREATE INDEX idx_login_session_user_time ON account_login_session (user_id, login_at DESC);
CREATE INDEX idx_login_session_live ON account_login_session (user_id, ended_at, expires_at);

-- Existing sessions keep working. Their browser/IP are recorded on the next authenticated request.
INSERT INTO account_login_session (id, user_id, session_id, login_at, observed_at, last_seen_at, expires_at)
SELECT gen_random_uuid(), u.id, s.session_id, s.creation_time,
       CAST(EXTRACT(EPOCH FROM CURRENT_TIMESTAMP) * 1000 AS BIGINT), s.last_access_time, s.expiry_time
FROM spring_session s JOIN app_user u ON u.student_code = s.principal_name
WHERE s.expiry_time > CAST(EXTRACT(EPOCH FROM CURRENT_TIMESTAMP) * 1000 AS BIGINT);
