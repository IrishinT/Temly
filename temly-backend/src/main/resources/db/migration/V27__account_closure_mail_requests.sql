-- Короткая бронь отправки. После сбоя процесса её можно перехватить при повторном запросе.
CREATE TABLE account_closure_mail_requests (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
