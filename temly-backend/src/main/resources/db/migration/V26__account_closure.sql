ALTER TABLE users
    ADD COLUMN account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN deletion_deadline TIMESTAMPTZ,
    ADD COLUMN cancellation_token_hash VARCHAR(64) UNIQUE,
    ALTER COLUMN email DROP NOT NULL,
    ALTER COLUMN password_hash DROP NOT NULL,
    ADD CONSTRAINT ck_users_account_status CHECK (
        account_status IN ('ACTIVE', 'DELETION_PENDING', 'CLOSED')
    ),
    ADD CONSTRAINT ck_users_closure_credentials CHECK (
        (account_status = 'CLOSED' AND email IS NULL AND password_hash IS NULL)
        OR (account_status <> 'CLOSED' AND email IS NOT NULL AND password_hash IS NOT NULL)
    ),
    ADD CONSTRAINT ck_users_closure_request CHECK (
        (account_status = 'DELETION_PENDING') = (deletion_deadline IS NOT NULL)
        AND (account_status = 'DELETION_PENDING') = (cancellation_token_hash IS NOT NULL)
    );

CREATE INDEX idx_users_deletion_deadline ON users (deletion_deadline, id)
    WHERE account_status = 'DELETION_PENDING';

CREATE TABLE account_closure_workspace_actions (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    workspace_id BIGINT NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    action VARCHAR(10) NOT NULL,
    successor_user_id BIGINT REFERENCES users(id),
    PRIMARY KEY (user_id, workspace_id),
    CHECK ((action = 'DELETE' AND successor_user_id IS NULL)
        OR (action = 'TRANSFER' AND successor_user_id IS NOT NULL AND successor_user_id <> user_id))
);
