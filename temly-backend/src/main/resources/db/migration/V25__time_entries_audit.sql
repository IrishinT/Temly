-- Аудит правок записей времени: кто и когда последний раз менял запись.
ALTER TABLE time_entries
    ADD COLUMN updated_by BIGINT NULL,
    ADD COLUMN updated_at TIMESTAMPTZ NULL;

ALTER TABLE time_entries
    ADD CONSTRAINT fk_time_entries_updated_by
        FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL;