-- новая колонка даты регистрации
ALTER TABLE users ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- заполнение колонки created_at временем создания личного воркспейса для старых записей
UPDATE users u
SET created_at = COALESCE(
    (
        SELECT w.created_at
        FROM workspace_members wm
        JOIN workspaces w ON w.id = wm.workspace_id
        WHERE wm.user_id = u.id AND w.is_personal = TRUE
        LIMIT 1
    ),
    u.created_at
);

-- Частичный индекс для быстрого поиска неподтверждённых аккаунтов
CREATE INDEX idx_users_unverified_created_at
ON users (created_at)
WHERE is_verified = FALSE;