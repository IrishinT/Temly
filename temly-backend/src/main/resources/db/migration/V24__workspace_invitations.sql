CREATE TABLE workspace_invitations (
    id                  BIGSERIAL PRIMARY KEY,
    workspace_id        BIGINT       NOT NULL,
    email               VARCHAR(254) NOT NULL,
    role                VARCHAR(20)  NOT NULL DEFAULT 'MEMBER',
    invited_by_user_id  BIGINT       NOT NULL,
    token_hash          VARCHAR(64)  NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    expires_at          TIMESTAMPTZ  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_invitations_workspace
        FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_invitations_invited_by
        FOREIGN KEY (invited_by_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_invitations_token_hash
        UNIQUE (token_hash)
);

-- Индекс для подсчёта активных мест воркспейса (seats = active + pending) и выборки списка инвайтов
CREATE INDEX idx_invitations_workspace_status
    ON workspace_invitations(workspace_id, status);

-- Индекс для быстрой проверки, не отправлен ли уже инвайт на эту почту
CREATE INDEX idx_invitations_workspace_email_status
    ON workspace_invitations(workspace_id, email, status);

-- Индекс для суточного лимита отправки инвайтов в воркспейсе
CREATE INDEX idx_invitations_workspace_created_at
    ON workspace_invitations(workspace_id, created_at);