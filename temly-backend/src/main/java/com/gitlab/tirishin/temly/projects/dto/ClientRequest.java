package com.gitlab.tirishin.temly.projects.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * hourlyRate необязателен: если не задан, для клиента используется ставка пространства.
 * Изменять ставку клиента может только роль с правом RATES_MANAGE.
 */
public record ClientRequest(
        @NotBlank(message = "Client name is required")
        @Size(min = 1, max = 100, message = "Client name must be between 1 and 100 characters")
        String name,

        @NotNull(message = "Color is required")
        PaletteColor color,

        @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
        String notes,

        @DecimalMin(value = "0", message = "Hourly rate cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Hourly rate must have at most 2 decimal places")
        BigDecimal hourlyRate
) {}