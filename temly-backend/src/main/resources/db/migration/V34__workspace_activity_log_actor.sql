ALTER TABLE workspace_activity_log
    ADD CONSTRAINT fk_workspace_activity_log_actor
        FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE RESTRICT;

CREATE INDEX idx_workspace_activity_actor
    ON workspace_activity_log (actor_user_id);
