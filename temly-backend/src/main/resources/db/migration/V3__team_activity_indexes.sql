-- Индекс для выборки записей в пространстве за сегодня
CREATE INDEX idx_time_entries_workspace_start_time
ON time_entries (workspace_id, start_time);

-- Индекс для быстрого поиска последней завершённой пользователем записи
CREATE INDEX idx_time_entries_workspace_user_end_time
ON time_entries (workspace_id, user_id, end_time DESC);