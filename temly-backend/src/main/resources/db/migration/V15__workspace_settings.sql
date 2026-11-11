-- Настройки пространства: реквизиты компании и валюта. Существующие пространства получают валюту по умолчанию
ALTER TABLE workspaces
    ADD COLUMN company_name VARCHAR(255),
    ADD COLUMN company_tax_id VARCHAR(12),
    ADD COLUMN company_address VARCHAR(500),
    ADD COLUMN currency_code VARCHAR(3) NOT NULL DEFAULT 'RUB';
