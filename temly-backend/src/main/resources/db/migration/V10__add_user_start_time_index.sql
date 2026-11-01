-- Индекс для подсчёта записей пользователя за сутки (лимит записей в день) во всех пространствах
CREATE INDEX idx_time_entries_user_start_time
ON time_entries (user_id, start_time);
