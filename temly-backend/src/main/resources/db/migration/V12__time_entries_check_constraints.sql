ALTER TABLE time_entries
    ADD CONSTRAINT chk_time_entries_end_after_start CHECK (end_time > start_time) NOT VALID;

ALTER TABLE time_entries
    ADD CONSTRAINT chk_time_entries_duration_non_negative CHECK (duration >= 0) NOT VALID;
