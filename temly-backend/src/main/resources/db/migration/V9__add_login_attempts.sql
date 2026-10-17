-- Счетчик неудачных входов по email. Без внешнего ключа на users: блокировка одинакова
-- для существующих и несуществующих адресов, чтобы нельзя было перечислять аккаунты
CREATE TABLE login_attempts (
    email VARCHAR(255) PRIMARY KEY,
    failed_count INT NOT NULL,
    last_failed_at TIMESTAMPTZ NOT NULL,
    locked_until TIMESTAMPTZ
);
