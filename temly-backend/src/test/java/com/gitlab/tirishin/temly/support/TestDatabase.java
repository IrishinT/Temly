package com.gitlab.tirishin.temly.support;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Очистка БД между тестами интеграционного контекста. Откат транзакцией не подходит: сервисы работают
 * через TransactionTemplate и коммитят сами.
 */
public final class TestDatabase {

    private static final String TRUNCATE_ALL_TABLES = """
            DO $$ BEGIN
              EXECUTE 'TRUNCATE ' || (SELECT string_agg(format('%I', tablename), ', ')
                FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history')
                || ' RESTART IDENTITY CASCADE';
            END $$;
            """;

    private TestDatabase() {
    }

    /**
     * Очищает все таблицы приложения, кроме истории миграций
     */
    public static void truncateAll(JdbcTemplate jdbc) {
        jdbc.execute(TRUNCATE_ALL_TABLES);
    }
}
