package com.gitlab.tirishin.temly.limits;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Значения ограничений инстанса из настроек application.limits.*.
 */
@ConfigurationProperties("application.limits")
public record LimitsProperties(
        @DefaultValue("true") boolean registrationEnabled,
        @DefaultValue("") String registrationAllowedDomains,
        @DefaultValue("-1") long maxUsers,
        @DefaultValue("2") long maxTeamWorkspacesPerUser,
        @DefaultValue("-1") long maxTeamWorkspaces,
        @DefaultValue("30") long maxMembersPerWorkspace,
        @DefaultValue("366") long maxReportRangeDays,
        @DefaultValue("500000") long maxReportRows,
        @DefaultValue("500000") long maxExportRows,
        @DefaultValue("100") long maxBatchSize,
        @DefaultValue("4") long maxTagsPerEntry,
        @DefaultValue("24") long maxEntryDurationHours,
        @DefaultValue("30") long maxBackdateDays,
        @DefaultValue("30") long maxActivityLogRangeDays,
        @DefaultValue("-1") long maxClientsPerWorkspace,
        @DefaultValue("-1") long maxProjectsPerWorkspace,
        @DefaultValue("-1") long maxTagsPerWorkspace,
        @DefaultValue("500") long maxEntriesPerUserPerDay,
        @DefaultValue("-1") long retentionDays,
        @DefaultValue("31") long activityLogRetentionDays,
        @DefaultValue("5") long unverifiedUserRetentionDays,
        @DefaultValue("500") long maxFilterItems,
        @DefaultValue("20") long maxInvitesPerWorkspacePerDay,
        @DefaultValue("7") long invitationTtlDays
) {}
