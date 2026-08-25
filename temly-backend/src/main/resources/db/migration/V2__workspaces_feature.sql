-- Создание таблицы пространств - workspaces
CREATE TABLE workspaces (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    is_personal BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    tmp_owner_id BIGINT -- временная колонка для миграции
);

-- Создание таблицы участников пространства - workspace_members
CREATE TABLE workspace_members (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_workspace_user UNIQUE (workspace_id, user_id)
);

-- Добавление FK workspace_id в таблицы projects и time_entries
ALTER TABLE projects ADD COLUMN workspace_id BIGINT;
ALTER TABLE time_entries ADD COLUMN workspace_id BIGINT;

-- ==== Дальше идёт миграция данных ====

-- 1) Создаем "Личное пространство" для каждого существующего пользователя
INSERT INTO workspaces (name, is_personal, created_at, tmp_owner_id)
SELECT 'Personal', true, NOW(), id
FROM users;

-- 2) Добавляем пользователей в их личные пространства с правом владения
INSERT INTO workspace_members (workspace_id, user_id, role, joined_at)
SELECT id, tmp_owner_id, 'OWNER', NOW()
FROM workspaces
WHERE tmp_owner_id IS NOT NULL;

-- 3) Перенос проектов: их привязка к новым пространствам их владельцев
UPDATE projects p
SET workspace_id = w.id
FROM workspaces w
WHERE p.user_id = w.tmp_owner_id;

-- 4) Перенос треков: привязка их к новым пространствам их владельцев
UPDATE time_entries t
SET workspace_id = w.id
FROM workspaces w
WHERE t.user_id = w.tmp_owner_id;

--- === Очистка и ограничения ===
ALTER TABLE workspaces DROP COLUMN tmp_owner_id;

-- Делаем workspace_id обязательным, удаляем user_id и добавляем уникальность имени
ALTER TABLE projects DROP COLUMN user_id;
ALTER TABLE projects ALTER COLUMN workspace_id SET NOT NULL;
ALTER TABLE projects ADD CONSTRAINT fk_projects_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE;
ALTER TABLE projects ADD CONSTRAINT uq_workspace_project_name UNIQUE (workspace_id, name);

-- Записи времени (TimeEntries): делаем workspace_id обязательным
ALTER TABLE time_entries ALTER COLUMN workspace_id SET NOT NULL;
ALTER TABLE time_entries ADD CONSTRAINT fk_time_entries_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE;

CREATE UNIQUE INDEX idx_workspace_single_owner ON workspace_members (workspace_id)  WHERE role = 'OWNER';