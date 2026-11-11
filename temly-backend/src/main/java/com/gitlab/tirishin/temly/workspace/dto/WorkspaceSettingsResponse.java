package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;

import java.math.BigDecimal;

/**
 * hourlyRate заполняется только для ролей с правом RATES_VIEW, для остальных null.
 */
public record WorkspaceSettingsResponse(
        String companyName,
        String companyCountry,
        String companyTaxId,
        String companyAddress,
        String currencyCode,
        boolean preventProjectDelete,
        boolean preventClientDelete,
        Integer editLockDays,
        String timeZone,
        BigDecimal hourlyRate
) {
    public static WorkspaceSettingsResponse fromEntity(WorkspaceEntity entity, boolean canViewRate) {
        return new WorkspaceSettingsResponse(
                entity.getCompanyName(),
                entity.getCompanyCountry(),
                entity.getCompanyTaxId(),
                entity.getCompanyAddress(),
                entity.getCurrencyCode(),
                entity.isPreventProjectDelete(),
                entity.isPreventClientDelete(),
                entity.getEditLockDays(),
                entity.getTimeZone(),
                canViewRate ? entity.getHourlyRate() : null
        );
    }
}