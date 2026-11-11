ALTER TABLE workspaces RENAME COLUMN prevent_delete TO prevent_project_delete;
ALTER TABLE workspaces ADD COLUMN prevent_client_delete BOOLEAN NOT NULL DEFAULT FALSE;
