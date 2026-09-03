package com.gitlab.tirishin.temly.models.dto.dashboard;

/**
 * Ячейка тепловой карты 7x24.
 * dayOfWeek: 1 (Пн) .. 7 (Вс)
 * hour: 0 .. 23
 */
public record HeatmapCellDto(
        int dayOfWeek,
        int hour,
        long seconds
) {}
