-- Запрет удаления проектов и блокировка правок записей старше N дней. NULL в edit_lock_days значит блокировка выключена
ALTER TABLE workspaces
    ADD COLUMN prevent_delete BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN edit_lock_days INT,
    ADD CONSTRAINT workspaces_edit_lock_days_positive CHECK (edit_lock_days IS NULL OR edit_lock_days > 0);