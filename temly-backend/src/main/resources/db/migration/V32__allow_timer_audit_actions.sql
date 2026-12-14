ALTER TABLE time_entry_audit_log
    DROP CONSTRAINT chk_time_entry_audit_action;

ALTER TABLE time_entry_audit_log
    ADD CONSTRAINT chk_time_entry_audit_action
        CHECK (action IN ('CREATED', 'UPDATED', 'DELETED', 'TIMER_STARTED', 'TIMER_STOPPED'));
