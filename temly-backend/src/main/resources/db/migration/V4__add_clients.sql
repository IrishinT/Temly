CREATE TABLE clients (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    color_id VARCHAR(20) NOT NULL,
    notes TEXT,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_workspace_client_name UNIQUE (workspace_id, name)
);

ALTER TABLE projects ADD COLUMN client_id BIGINT REFERENCES clients(id) ON DELETE RESTRICT;
ALTER TABLE projects ADD COLUMN is_archived BOOLEAN NOT NULL DEFAULT FALSE;

INSERT INTO clients (workspace_id, name, color_id, notes)
SELECT id, 'Internal', 'COLOR_01', 'Default client for internal projects'
FROM workspaces;

UPDATE projects p SET client_id = c.id
FROM clients c WHERE p.workspace_id = c.workspace_id AND c.name = 'Internal';

ALTER TABLE projects ALTER COLUMN client_id SET NOT NULL;

CREATE INDEX idx_projects_client_id ON projects(client_id);