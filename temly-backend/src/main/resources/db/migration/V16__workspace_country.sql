-- Страна пространства: задаёт формат налогового номера и подписи полей. Длина налогового номера расширена под разные страны
ALTER TABLE workspaces
    ADD COLUMN company_country VARCHAR(2) NOT NULL DEFAULT 'RU',
    ALTER COLUMN company_tax_id TYPE VARCHAR(32);
