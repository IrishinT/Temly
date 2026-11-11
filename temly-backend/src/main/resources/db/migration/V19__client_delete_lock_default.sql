ALTER TABLE workspaces ALTER COLUMN prevent_client_delete SET DEFAULT TRUE;
UPDATE workspaces SET prevent_client_delete = TRUE;
