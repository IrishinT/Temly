CREATE TABLE tags (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name VARCHAR(50) NOT NULL,
    color_id VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_workspace_tag_name UNIQUE (workspace_id, name)
);

CREATE INDEX idx_tags_workspace_id ON tags(workspace_id);

CREATE TABLE time_entry_tags (
    time_entry_id BIGINT NOT NULL REFERENCES time_entries(id) ON DELETE CASCADE,
    tag_id BIGINT NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    CONSTRAINT pk_time_entry_tags PRIMARY KEY (time_entry_id, tag_id)
);

CREATE INDEX idx_time_entry_tags_tag_id ON time_entry_tags(tag_id);