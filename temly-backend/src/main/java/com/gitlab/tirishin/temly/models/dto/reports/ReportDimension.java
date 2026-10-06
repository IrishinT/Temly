package com.gitlab.tirishin.temly.models.dto.reports;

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
