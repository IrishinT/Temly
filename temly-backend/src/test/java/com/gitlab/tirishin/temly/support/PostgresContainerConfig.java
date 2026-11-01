package com.gitlab.tirishin.temly.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Общий PostgreSQL в Docker на весь прогон тестов. Контейнер стартует один раз и не зависит от dev-базы:
 * {@code @ServiceConnection} подставляет его адрес в spring.datasource.*, а Flyway накатывает миграции на него.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresContainerConfig {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    /**
     * Контейнер, уже запущенный статически, отдаём Spring как источник подключения
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
