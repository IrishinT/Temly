package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityLogEvent;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityResponse;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogBatchRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WorkspaceActivityLogService {

    private static final int MAX_PAGE_SIZE = 50;
    private final WorkspaceActivityLogRepository activityLogRepository;
    private final WorkspaceActivityLogBatchRepository activityLogBatchRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final LimitsProperties limits;

    @Transactional(readOnly = true)
    public Page<WorkspaceActivityResponse> getHistory(
            Instant from,
            Instant to,
            Long actorUserId,
            List<WorkspaceActivityEventType> eventTypes,
            Pageable pageable
    ) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.WORKSPACE_ACTIVITY_VIEW);

        if (from != null && to != null && to.isBefore(from)) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Activity log end time is before start time");
        }

        Instant effectiveFrom;
        Instant effectiveTo;
        long maxRangeDays = limits.maxActivityLogRangeDays();
        if (maxRangeDays > 0) {
            Instant rangeEnd = to == null ? Instant.now() : to;
            Instant rangeStart = from == null ? rangeEnd.minus(Duration.ofDays(maxRangeDays)) : from;
            if (rangeEnd.isBefore(rangeStart)) {
                throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Activity log end time is before start time");
            }
            if (Duration.between(rangeStart, rangeEnd).compareTo(Duration.ofDays(maxRangeDays)) > 0) {
                throw new BadRequestException(
                        ErrorCode.INVALID_PARAMETER,
                        "Activity log range exceeds the maximum of " + maxRangeDays + " days"
                );
            }
            effectiveFrom = rangeStart;
            effectiveTo = rangeEnd;
        } else {
            effectiveFrom = from;
            effectiveTo = to;
        }

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Pageable boundedPageable = PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Specification<WorkspaceActivityLogEntity> specification = (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("workspace").get("id"), workspaceId));
            if (effectiveFrom != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), effectiveFrom));
            }
            if (effectiveTo != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), effectiveTo));
            }
            if (actorUserId != null) {
                predicates.add(criteriaBuilder.equal(root.get("actor").get("id"), actorUserId));
            }
            if (eventTypes != null && !eventTypes.isEmpty()) {
                predicates.add(root.get("eventType").in(eventTypes));
            }
            return criteriaBuilder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };

        return activityLogRepository.findAll(specification, boundedPageable)
                .map(WorkspaceActivityResponse::fromEntity);
    }

    @Transactional
    public void record(
            Long workspaceId,
            Long actorUserId,
            WorkspaceActivityEventType eventType,
            WorkspaceActivitySubjectType subjectType,
            Long subjectId,
            Map<String, Object> details
    ) {
        activityLogRepository.save(WorkspaceActivityLogEntity.builder()
                .workspace(workspaceRepository.getReferenceById(workspaceId))
                .actor(actorUserId == null ? null : userRepository.getReferenceById(actorUserId))
                .eventType(eventType)
                .subjectType(subjectType)
                .subjectId(subjectId)
                .details(details)
                .build());
    }

    @Transactional
    public void recordBatch(List<WorkspaceActivityLogEvent> events) {
        activityLogBatchRepository.insertBatch(events);
    }
}
