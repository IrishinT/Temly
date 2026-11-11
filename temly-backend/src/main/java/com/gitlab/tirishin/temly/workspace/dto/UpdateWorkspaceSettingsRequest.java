package com.gitlab.tirishin.temly.workspace.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Полная замена настроек пространства. Необязательные поля передаются как null, чтобы очистить их.
 * Страна по умолчанию RU. Формат налогового номера проверяется в сервисе по правилу выбранной страны.
 * preventProjectDelete по умолчанию false, preventClientDelete по умолчанию true, editLockDays null означает, что блокировка выключена.
 */
public record UpdateWorkspaceSettingsRequest(
        @Size(max = 255, message = "Company name must be at most 255 characters")
        String companyName,

        @Size(max = 32, message = "Company tax ID must be at most 32 characters")
        String companyTaxId,

        @Pattern(regexp = "^[A-Z]{2}$", message = "Company country must be an ISO 3166-1 alpha-2 code")
        String companyCountry,

        @Size(max = 500, message = "Company address must be at most 500 characters")
        String companyAddress,

        @NotBlank(message = "Currency code is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency code must be 3 uppercase letters (ISO 4217)")
        String currencyCode,

        Boolean preventProjectDelete,

        Boolean preventClientDelete,

        @Min(value = 1, message = "Edit lock must be at least 1 day")
        @Max(value = 3650, message = "Edit lock must be at most 3650 days")
        Integer editLockDays,

        @Size(max = 64, message = "Time zone must be at most 64 characters")
        String timeZone,

        @DecimalMin(value = "0", message = "Hourly rate cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Hourly rate must have at most 2 decimal places")
        BigDecimal hourlyRate
) {
}