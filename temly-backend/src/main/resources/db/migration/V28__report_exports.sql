CREATE TABLE report_exports (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT REFERENCES workspaces (id) ON DELETE SET NULL,
    created_by_user_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    storage_key UUID NOT NULL UNIQUE,
    file_name VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_report_exports_expiration CHECK (expires_at > created_at)
);

CREATE INDEX idx_report_exports_workspace_created_at
    ON report_exports (workspace_id, created_at DESC, id DESC);

CREATE INDEX idx_report_exports_expires_at
    ON report_exports (expires_at);
