package com.gitlab.tirishin.temly.workspace.controller;

import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityResponse;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace-activity")
@RequiredArgsConstructor
public class WorkspaceActivityLogController {

    private final WorkspaceActivityLogService activityLogService;

    @GetMapping
    public ResponseEntity<@NonNull Page<WorkspaceActivityResponse>> getHistory(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) Long actorUserId,
            @RequestParam(required = false) List<WorkspaceActivityEventType> eventTypes,
            @PageableDefault(size = 50) Pageable pageable
    ) {
        Page<WorkspaceActivityResponse> response = activityLogService.getHistory(
                from, to, actorUserId, eventTypes, pageable
        );
        return ResponseEntity.ok(response);
    }
}
