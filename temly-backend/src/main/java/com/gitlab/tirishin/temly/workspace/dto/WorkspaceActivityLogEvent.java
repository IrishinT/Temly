package com.gitlab.tirishin.temly.workspace.dto;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;

import java.util.Map;

public record WorkspaceActivityLogEvent(
        Long workspaceId,
        Long actorUserId,
        WorkspaceActivityEventType eventType,
        WorkspaceActivitySubjectType subjectType,
        Long subjectId,
        Map<String, Object> details
) {}
