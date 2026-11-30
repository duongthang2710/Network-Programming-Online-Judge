CREATE TABLE app_user (
    id UUID PRIMARY KEY,
    student_code VARCHAR(32) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(16) NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE question (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL UNIQUE,
    source_code INTEGER NOT NULL UNIQUE,
    alias VARCHAR(64) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    protocol_type VARCHAR(40) NOT NULL,
    level VARCHAR(16) NOT NULL CHECK (level IN ('EASY', 'MEDIUM', 'HARD')),
    source_status VARCHAR(24) NOT NULL,
    is_public BOOLEAN NOT NULL,
    current_version_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE question_version (
    id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    version INTEGER NOT NULL CHECK (version > 0),
    source_checksum CHAR(64) NOT NULL,
    statement_html TEXT NOT NULL,
    manifest_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    support_status VARCHAR(32) NOT NULL CHECK (
        support_status IN (
            'UNASSESSED',
            'INFERRED_CONTRACT',
            'NEEDS_QUESTION_DECISION',
            'SUPPORTED',
            'DISABLED'
        )
    ),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (question_id, version)
);

ALTER TABLE question
    ADD CONSTRAINT fk_question_current_version
    FOREIGN KEY (current_version_id) REFERENCES question_version(id);

CREATE TABLE attempt (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id),
    question_version_id UUID NOT NULL REFERENCES question_version(id),
    runtime_qcode_hash CHAR(64) NOT NULL UNIQUE,
    state VARCHAR(32) NOT NULL,
    verdict VARCHAR(32),
    seed BIGINT NOT NULL,
    reference_time TIMESTAMPTZ NOT NULL,
    input_json JSONB,
    expected_json JSONB,
    error_code VARCHAR(64),
    started_at TIMESTAMPTZ NOT NULL,
    deadline_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    version INTEGER NOT NULL DEFAULT 0,
    CHECK (deadline_at > started_at),
    CHECK (finished_at IS NULL OR finished_at >= started_at)
);

CREATE TABLE attempt_event (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES attempt(id) ON DELETE CASCADE,
    stage VARCHAR(40) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    safe_metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_question_protocol_level
    ON question (protocol_type, level);

CREATE INDEX idx_attempt_user_question_started
    ON attempt (user_id, question_version_id, started_at DESC);

CREATE INDEX idx_attempt_state_deadline
    ON attempt (state, deadline_at);

CREATE INDEX idx_attempt_event_attempt_time
    ON attempt_event (attempt_id, occurred_at);

