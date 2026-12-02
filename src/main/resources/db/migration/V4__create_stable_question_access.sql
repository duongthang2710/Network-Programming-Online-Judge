CREATE TABLE question_access (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id),
    question_version_id UUID NOT NULL REFERENCES question_version(id),
    scope_type VARCHAR(16) NOT NULL CHECK (scope_type IN ('PRACTICE', 'EXAM')),
    scope_key VARCHAR(96) NOT NULL,
    qcode VARCHAR(8) NOT NULL,
    qcode_hash CHAR(64) NOT NULL,
    valid_until TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (user_id, question_version_id, scope_key),
    UNIQUE (user_id, qcode_hash)
);

CREATE INDEX idx_question_access_credentials
    ON question_access (user_id, qcode_hash)
    WHERE revoked_at IS NULL;

ALTER TABLE attempt
    DROP CONSTRAINT IF EXISTS attempt_runtime_qcode_hash_key;

CREATE INDEX idx_attempt_runtime_credentials
    ON attempt (user_id, runtime_qcode_hash, started_at DESC);

ALTER TABLE exam_session_item
    ADD COLUMN question_access_id UUID UNIQUE REFERENCES question_access(id);
