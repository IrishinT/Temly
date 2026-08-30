package com.gitlab.tirishin.temly.models.dto.dashboard;

import java.time.LocalDate;

/**
 * Точка графика накопительной кривой (S-curve).
 */
public record CumulativePointDto(
        LocalDate date,
        long cumulativeSeconds
) {}
