ALTER TABLE app_user DROP CONSTRAINT app_user_status_check;
ALTER TABLE app_user ADD CONSTRAINT app_user_status_check
    CHECK (status IN ('PENDING', 'ACTIVE', 'DISABLED'));

-- Accounts created before the approval workflow have never been reviewed.
UPDATE app_user
SET status = 'PENDING', updated_at = NOW()
WHERE role = 'USER' AND status = 'ACTIVE';

CREATE TABLE account_review_event (
    id UUID PRIMARY KEY,
    target_user_id UUID NOT NULL REFERENCES app_user(id),
    reviewer_user_id UUID NOT NULL REFERENCES app_user(id),
    previous_status VARCHAR(16) NOT NULL CHECK (
        previous_status IN ('PENDING', 'ACTIVE', 'DISABLED')
    ),
    new_status VARCHAR(16) NOT NULL CHECK (
        new_status IN ('PENDING', 'ACTIVE', 'DISABLED')
    ),
    reviewed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_app_user_role_status ON app_user(role, status, created_at DESC);
CREATE INDEX idx_account_review_target ON account_review_event(target_user_id, reviewed_at DESC);

-- Every imported question is visible to approved accounts. The HTTP API remains authenticated.
UPDATE question SET is_public = TRUE, updated_at = NOW();
