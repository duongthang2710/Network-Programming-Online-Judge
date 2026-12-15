CREATE INDEX idx_attempt_leaderboard_closed
    ON attempt (user_id, question_version_id, finished_at)
    INCLUDE (runtime_qcode_hash, verdict)
    WHERE state = 'CLOSED' AND verdict IS NOT NULL;

CREATE INDEX idx_exam_session_template_user
    ON exam_session (template_id, user_id, started_at);
