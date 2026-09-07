package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.WorkspacePermission;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.models.dashboard.DashboardOverviewResponse;
import com.gitlab.tirishin.temly.models.dto.dashboard.*;
import com.gitlab.tirishin.temly.models.dto.teamactivity.ProjectShareDto;
import com.gitlab.tirishin.temly.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.services.helpers.AnalyticsUtils;
import com.gitlab.tirishin.temly.services.helpers.DashboardCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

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
            Long requestedUserId,
            Long projectId
    ) {
        // Валидация входных дат
        if (from == null || to == null) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Dates 'from' and 'to' are required");
        }
        if (!from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceRole role = WorkspaceContextHolder.getRole();

        // Рядовой сотрудник видит только себя
        boolean canViewAll = WorkspaceContextHolder.hasPermission(WorkspacePermission.ALL_REPORTS_VIEW);

        Long filterUserId = requestedUserId;
        if (!canViewAll) {
            filterUserId = currentUserId;
        }

        // Выборка данных из БД
        int totalMembersCount = (int) workspaceMemberRepository.countByWorkspaceId(workspaceId);
        List<TimeEntryEntity> entries = timeEntryRepository.findAllCompletedInPeriodForAnalytics(
                workspaceId, from, to, filterUserId, projectId
        );

        // Подготовка часового пояса и списка дат
        ZoneId zoneId = AnalyticsUtils.parseZoneId(tzString);
        List<LocalDate> dates = calculator.getDatesBetween(from, to, zoneId);

        // Делегирование расчетов калькулятору
        DashboardSummaryDto summary = calculator.calculateSummary(entries, totalMembersCount, zoneId);
        List<TimelineDayDto> timeline = calculator.calculateTimeline(entries, dates, zoneId);
        List<CumulativePointDto> cumulative = calculator.calculateCumulativeCurve(timeline);
        List<ProjectTrendDto> trends = calculator.calculateProjectTrends(entries, dates, zoneId);
        List<ProjectShareDto> shares = calculator.calculateProjectShares(entries);
        List<HeatmapCellDto> heatmap = calculator.calculateHeatmap(entries, zoneId);
        List<WorkScheduleDayDto> schedule = calculator.calculateWorkSchedule(entries, dates, zoneId);
        List<TopTimeEaterDto> topTimeEaters = calculator.calculateTopTimeEaters(entries, 5);

        // Загрузка команды скрывается для рядовых участников (чтобы не было видно чужих часов)
        List<MemberWorkloadDto> teamWorkload;
        if (!canViewAll) {
            teamWorkload = Collections.emptyList();
        } else {
            teamWorkload = calculator.calculateTeamWorkload(entries);
        }

        // Сборка итогового ответа
        return new DashboardOverviewResponse(
                summary,
                timeline,
                cumulative,
                trends,
                shares,
                heatmap,
                schedule,
                topTimeEaters,
                teamWorkload
        );
    }
}