package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class WorkspaceActivityLogService {

    private static final int MAX_PAGE_SIZE = 50;

    private final WorkspaceActivityLogRepository activityLogRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<WorkspaceActivityLogEntity> getHistory(Pageable pageable) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.WORKSPACE_ACTIVITY_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Pageable boundedPageable = PageRequest.of(
                pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), pageable.getSort()
        );
        return activityLogRepository.findAllByWorkspaceIdOrderByOccurredAtDescIdDesc(workspaceId, boundedPageable);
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
}
