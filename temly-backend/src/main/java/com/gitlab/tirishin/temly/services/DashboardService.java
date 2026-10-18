package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.models.dashboard.DashboardOverviewResponse;
import com.gitlab.tirishin.temly.models.dto.dashboard.ProjectShareDto;
import com.gitlab.tirishin.temly.models.timer.TimeEntryResponse;
import com.gitlab.tirishin.temly.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.services.helpers.AnalyticsUtils;
import com.gitlab.tirishin.temly.services.helpers.DashboardCalculator;
import com.gitlab.tirishin.temly.models.dto.dashboard.*;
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
                workspaceId, from, to, targetUserId
        );

        ZoneId zoneId = AnalyticsUtils.parseZoneId(tzString);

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