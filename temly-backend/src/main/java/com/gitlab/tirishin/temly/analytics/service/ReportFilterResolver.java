package com.gitlab.tirishin.temly.analytics.service;

import com.gitlab.tirishin.temly.analytics.dto.report.InvoiceEstimateRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportEntriesRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryFilter;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntrySpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.BATCH_TOO_LARGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INVALID_TIME_RANGE;

/**
 * Проверяет параметры отчётов и переводит их в фильтр выборки.
 * Общая часть для сводки, экспорта, счёта и вкладки «Записи».
 */
@Component
@RequiredArgsConstructor
public class ReportFilterResolver {

    private final TimeEntryRepository timeEntryRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;

    public TimeEntryFilter resolve(Long currentUserId, ReportSummaryRequest request) {
        return resolve(currentUserId, request.from(), request.to(), request.clientIds(), request.projectIds(),
                request.userIds(), request.tagIds(), request.includeWithoutProject(), request.searchQuery());
    }

    public TimeEntryFilter resolve(Long currentUserId, ReportEntriesRequest request) {
        return resolve(currentUserId, request.from(), request.to(), request.clientIds(), request.projectIds(),
                request.userIds(), request.tagIds(), request.includeWithoutProject(), request.searchQuery());
    }

    public TimeEntryFilter resolve(Long currentUserId, InvoiceEstimateRequest request) {
        return resolve(currentUserId, request.from(), request.to(), request.clientIds(), request.projectIds(),
                request.userIds(), request.tagIds(), request.includeWithoutProject(), request.searchQuery());
    }

    public TimeEntryFilter resolve(Long currentUserId, ReportExportRequest request) {
        return resolve(currentUserId, request.from(), request.to(), request.clientIds(), request.projectIds(),
                request.userIds(), request.tagIds(), request.includeWithoutProject(), request.searchQuery());
    }

    /**
     * Записи по фильтру с ограничением по количеству строк. Лимит уже учитывает +1 строку,
     * поэтому вызывающий код сравнивает размер с лимитом через requireListWithin.
     */
    public List<TimeEntryEntity> fetchRows(TimeEntryFilter filter, long maxRows) {
        Sort sort = Sort.by(Sort.Direction.ASC, "startTime");
        Pageable cap = limitsService.rowsPage(maxRows);
        if (cap.isUnpaged()) {
            return timeEntryRepository.findAll(TimeEntrySpecifications.finishedMatching(filter), sort);
        }
        return timeEntryRepository.findAll(
                TimeEntrySpecifications.finishedMatching(filter),
                PageRequest.of(cap.getPageNumber(), cap.getPageSize(), sort)
        ).getContent();
    }

    private TimeEntryFilter resolve(Long currentUserId, Instant from, Instant to, List<Long> clientIds,
                                    List<Long> projectIds, List<Long> userIds, List<Long> tagIds,
                                    Boolean includeWithoutProject, String searchQuery) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new BadRequestException(INVALID_TIME_RANGE, "Start date 'from' must be strictly before 'to'");
        }
        limitsService.requireReportRangeWithinLimit(from, to);

        requireWithinFilterLimit(clientIds);
        requireWithinFilterLimit(projectIds);
        requireWithinFilterLimit(userIds);
        requireWithinFilterLimit(tagIds);

        // В личном пространстве отчёт строится только по своим записям
        List<Long> effectiveUserIds = WorkspaceContextHolder.canViewTeamReports()
                ? userIds
                : List.of(currentUserId);

        String trimmedSearch = searchQuery == null || searchQuery.isBlank() ? null : searchQuery.trim();

        return new TimeEntryFilter(
                WorkspaceContextHolder.getRequiredWorkspaceId(),
                from,
                to,
                effectiveUserIds,
                clientIds,
                projectIds,
                includeWithoutProject == null || includeWithoutProject,
                tagIds,
                trimmedSearch
        );
    }

    private void requireWithinFilterLimit(List<Long> ids) {
        if (ids != null) {
            limitsService.requireListWithin(limits.maxFilterItems(), ids, BATCH_TOO_LARGE);
        }
    }
}
