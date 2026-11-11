package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.dashboard.DashboardOverviewResponse;
import com.gitlab.tirishin.temly.analytics.dto.dashboard.ProjectShareDto;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.analytics.helper.DashboardCalculator;
import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final TimeEntryRepository timeEntryRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final DashboardCalculator calculator;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceTimeZoneResolver timeZoneResolver;

    /**
     * Получить полный пакет данных для дашборда за выбранный период
     */
    public DashboardOverviewResponse getDashboard(
            Long currentUserId,
            Instant from,
            Instant to,
            String tzString,
            Long requestedUserId
    ) {
        // Валидация входных дат
        if (from == null || to == null) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Dates 'from' and 'to' are required");
        }
        if (!from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }

        limitsService.requireReportRangeWithinLimit(from, to);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        // Рядовой сотрудник может смотреть только свой дашборд.
        Long targetUserId = currentUserId;
        if (requestedUserId != null && !requestedUserId.equals(currentUserId)) {
            if (!WorkspaceContextHolder.canViewTeamReports()) {
                throw new AccessDeniedException(ACCESS_DENIED, "No permission to view other members' dashboard");
            }
            targetUserId = requestedUserId;
        }

        // Выборка данных через новый метод (с FETCH JOIN клиента и тегов)
        List<TimeEntryEntity> entries = timeEntryRepository.findAllCompletedInPeriodForDashboard(
                workspaceId, from, to, targetUserId, limitsService.rowsPage(limits.maxReportRows())
        );
        limitsService.requireListWithin(limits.maxReportRows(), entries, REPORT_TOO_LARGE);

        ZoneId zoneId = AnalyticsUtils.parseZoneId(timeZoneResolver.resolve(workspaceId, tzString));

        // Маппим плоский список для фронтенда
        List<TimeEntryResponse> timeEntriesList = entries.stream()
                .sorted((a, b) -> b.getStartTime().compareTo(a.getStartTime())) // Новые сверху
                .map(TimeEntryResponse::fromEntity)
                .toList();

        return new DashboardOverviewResponse(
                calculator.calculateSummary(entries, zoneId),
                calculator.calculateNestedClientShares(entries),
                calculator.calculateTimeline(entries, from, to, zoneId),
                calculator.calculateAveragePulse(entries, from, to, zoneId),
                timeEntriesList
        );
    }
}