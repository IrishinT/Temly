-- Индекс для удаления старых завершённых записей пачками (срок хранения): выборка по start_time
-- без привязки к пользователю или пространству; запущенные таймеры в индекс не попадают
CREATE INDEX idx_time_entries_finished_start_time
ON time_entries (start_time)
WHERE end_time IS NOT NULL;
