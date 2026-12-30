ALTER TABLE time_entries ADD COLUMN original_start_time TIMESTAMPTZ;

UPDATE time_entries SET original_start_time = start_time;

ALTER TABLE time_entries ALTER COLUMN original_start_time SET NOT NULL;
