package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityLogEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceActivityLogRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class WorkspaceActivityLogService {

    private final WorkspaceActivityLogRepository activityLogRepository;
    private final WorkspaceRepository workspaceRepository;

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
                .actorUserId(actorUserId)
                .eventType(eventType)
                .subjectType(subjectType)
                .subjectId(subjectId)
                .details(details)
                .build());
    }
}
