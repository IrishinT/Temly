-- Версия токенов пользователя: растёт при смене и сбросе пароля, access-токены с меньшей версией перестают приниматься
ALTER TABLE users ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0;
