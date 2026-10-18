package com.gitlab.tirishin.temly.live;

import com.gitlab.tirishin.temly.analytics.dto.dashboard.ProjectShareDto;
import com.gitlab.tirishin.temly.analytics.helper.AnalyticsUtils;
import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.live.dto.HourlyPulseDto;
import com.gitlab.tirishin.temly.live.dto.TeamActivityResponse;
import com.gitlab.tirishin.temly.live.dto.TeamActivitySummaryDto;
import com.gitlab.tirishin.temly.live.dto.TeamMemberStatusDto;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamActivityService {

    private final TimeEntryRepository timeEntryRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final TeamActivityCalculator activityCalculator;

    /**
     * Получить мониторинг активности команды за сегодня
     */
    public TeamActivityResponse getTeamActivity(
            String tzString,
            Long filterUserId,
            Long filterProjectId
    ) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TEAM_ACTIVITY_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceRole role = WorkspaceContextHolder.getRole();

        // Проверка прав доступа
        if (role == null || role == WorkspaceRole.MEMBER) {
            throw new AccessDeniedException(
                    ErrorCode.ACCESS_DENIED,
                    "Only workspace MANAGER or higher can view team activity"
            );
        }

        // Временные рамки
        ZoneId zoneId = AnalyticsUtils.parseZoneId(tzString);
        Instant now = Instant.now();
        ZonedDateTime startOfDayZoned = ZonedDateTime.now(zoneId).truncatedTo(ChronoUnit.DAYS);
        Instant startOfToday = startOfDayZoned.toInstant();

        // Выборка данных
        List<WorkspaceMemberEntity> members = workspaceMemberRepository.findAllByWorkspaceId(workspaceId);
        List<TimeEntryEntity> todayEntries = timeEntryRepository.findAllTodayEntriesWithProjectAndUser(workspaceId, startOfToday);
        List<TimeEntryEntity> lastCompletedEntries = timeEntryRepository.findLastCompletedEntriesPerUser(workspaceId);

        Map<Long, TimeEntryEntity> lastCompletedByUser = lastCompletedEntries.stream()
                .collect(Collectors.toMap(e -> e.getUser().getId(), e -> e, (a, _) -> a));

        Map<Long, List<TimeEntryEntity>> entriesByUser = todayEntries.stream()
                .collect(Collectors.groupingBy(e -> e.getUser().getId()));

        // Делегирование расчетов калькулятору
        List<TeamMemberStatusDto> memberStatuses = activityCalculator.calculateMemberStatuses(
                members, entriesByUser, lastCompletedByUser, startOfToday, now, filterUserId, filterProjectId
        );

        List<TimeEntryEntity> filteredEntries = activityCalculator.filterEntries(todayEntries, filterUserId, filterProjectId);
        List<HourlyPulseDto> hourlyPulse = activityCalculator.calculateHourlyPulse(filteredEntries, startOfDayZoned, now);
        List<ProjectShareDto> projectShare = activityCalculator.calculateProjectShare(filteredEntries, startOfToday, now);
        TeamActivitySummaryDto summary = activityCalculator.calculateSummary(memberStatuses);

        return new TeamActivityResponse(summary, hourlyPulse, projectShare, memberStatuses);
    }
}