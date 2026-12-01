CREATE TABLE exam_template (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    duration_seconds INTEGER NOT NULL CHECK (duration_seconds BETWEEN 60 AND 14400),
    review_policy VARCHAR(24) NOT NULL CHECK (review_policy IN ('AFTER_FINISH', 'AFTER_DEADLINE', 'NONE')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE exam_template_question (
    template_id UUID NOT NULL REFERENCES exam_template(id) ON DELETE CASCADE,
    question_version_id UUID NOT NULL REFERENCES question_version(id),
    position INTEGER NOT NULL CHECK (position > 0),
    points INTEGER NOT NULL CHECK (points > 0),
    PRIMARY KEY (template_id, position),
    UNIQUE (template_id, question_version_id)
);

CREATE TABLE exam_session (
    id UUID PRIMARY KEY,
    template_id UUID NOT NULL REFERENCES exam_template(id),
    user_id UUID NOT NULL REFERENCES app_user(id),
    state VARCHAR(16) NOT NULL CHECK (state IN ('ACTIVE', 'FINISHED', 'EXPIRED')),
    started_at TIMESTAMPTZ NOT NULL,
    deadline_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    CHECK (deadline_at > started_at)
);

CREATE TABLE exam_session_item (
    session_id UUID NOT NULL REFERENCES exam_session(id) ON DELETE CASCADE,
    question_version_id UUID NOT NULL REFERENCES question_version(id),
    position INTEGER NOT NULL,
    points INTEGER NOT NULL CHECK (points > 0),
    attempt_id UUID REFERENCES attempt(id),
    PRIMARY KEY (session_id, position),
    UNIQUE (attempt_id)
);

CREATE INDEX idx_exam_session_user_started ON exam_session (user_id, started_at DESC);
CREATE INDEX idx_exam_session_deadline ON exam_session (state, deadline_at);
