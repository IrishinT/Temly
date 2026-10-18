package com.gitlab.tirishin.temly.analytics.dto.report;

public enum ReportDimension {
    /**
     * Группировка по клиенту
     */
    CLIENT,

    /**
     * Группировка по проекту
     */
    PROJECT,

    /**
     * Группировка по сотруднику (исполнителю)
     */
    USER,

    /**
     * Группировка по календарному дню (в таймзоне клиента)
     */
    DATE,

    /**
     * Группировка по описанию / названию задачи
     */
    DESCRIPTION
}
