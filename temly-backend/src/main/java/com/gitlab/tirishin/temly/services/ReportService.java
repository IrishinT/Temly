package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.models.dto.reports.ReportTreeNodeDto;
import com.gitlab.tirishin.temly.models.reports.ReportSummaryRequest;
import com.gitlab.tirishin.temly.models.reports.ReportSummaryResponse;
import com.gitlab.tirishin.temly.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.services.helpers.AnalyticsUtils;
import com.gitlab.tirishin.temly.services.helpers.ReportTreeBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.*;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.INVALID_TIME_RANGE;
import static com.gitlab.tirishin.temly.exceptions.ErrorCode.VALIDATION_FAILED;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final TimeEntryRepository timeEntryRepository;
    private final ReportTreeBuilder reportTreeBuilder;

    /**
     * Построение динамического сводного отчета на основе цепочки группировки.
     */
    public ReportSummaryResponse generateSummaryReport(Long currentUserId, ReportSummaryRequest request) {
        // Валидация дат
        Instant from = request.from();
        Instant to = request.to();
        if (from == null || to == null) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Dates 'from' and 'to' are required");
        }
        if (!from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }

        // Валидация цепочки группировки
        if (request.groupBy() == null || request.groupBy().isEmpty()) {
            throw new BadRequestException(VALIDATION_FAILED, "Grouping chain 'groupBy' cannot be empty");
        }
        if (new HashSet<>(request.groupBy()).size() != request.groupBy().size()) {
            throw new BadRequestException(VALIDATION_FAILED, "Duplicate dimensions are not allowed in 'groupBy'");
        }

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceRole role = WorkspaceContextHolder.getRole();

        // Рядовой участник видит только свои записи
        List<Long> effectiveUserIds = request.userIds();
        if (role == WorkspaceRole.MEMBER) {
            effectiveUserIds = List.of(currentUserId);
        }

        // Подготовка параметров для SQL-запроса
        boolean hasUserFilter = effectiveUserIds != null && !effectiveUserIds.isEmpty();
        Collection<Long> userIdsParam = hasUserFilter ? effectiveUserIds : Collections.singletonList(-1L);

        boolean hasProjectFilter = request.projectIds() != null && !request.projectIds().isEmpty();
        Collection<Long> projectIdsParam = hasProjectFilter ? request.projectIds() : Collections.singletonList(-1L);

        boolean includeWithoutProject = request.includeWithoutProject() == null || request.includeWithoutProject();

        boolean hasSearchQuery = request.searchQuery() != null && !request.searchQuery().isBlank();
        String searchQuery = hasSearchQuery ? request.searchQuery().trim() : "";

        // Выборка данных из БД
        List<TimeEntryEntity> entries = timeEntryRepository.findAllForReport(
                workspaceId,
                from,
                to,
                hasUserFilter,
                userIdsParam,
                hasProjectFilter,
                projectIdsParam,
                includeWithoutProject,
                hasSearchQuery,
                searchQuery
        );

        // Подготовка таймзоны и общих показателей
        ZoneId zoneId = AnalyticsUtils.parseZoneId(request.tz());
        long grandTotalSeconds = entries.stream()
                .mapToLong(AnalyticsUtils::getEffectiveDuration)
                .sum();

        // Построение рекурсивного дерева
        List<ReportTreeNodeDto> roots = reportTreeBuilder.buildTree(
                entries,
                request.groupBy(),
                0,
                grandTotalSeconds,
                zoneId
        );

        return new ReportSummaryResponse(
                grandTotalSeconds,
                entries.size(),
                roots
        );
    }
}