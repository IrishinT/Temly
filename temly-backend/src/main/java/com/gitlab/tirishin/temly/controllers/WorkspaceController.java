package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.dto.workspace.CreateWorkspaceRequest;
import com.gitlab.tirishin.temly.models.dto.workspace.UpdateWorkspaceRequest;
import com.gitlab.tirishin.temly.models.dto.workspace.UserWorkspaceResponse;
import com.gitlab.tirishin.temly.models.dto.workspace.WorkspaceResponse;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.WorkspaceService;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    /**
     * Создать новое пространство
     */
    @PostMapping
    public ResponseEntity<@NonNull WorkspaceResponse> createWorkspace(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody CreateWorkspaceRequest request
    ) {
        WorkspaceResponse response = workspaceService.createWorkspace(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить список всех пространств текущего пользователя (с его ролями в них)
     */
    @GetMapping
    public ResponseEntity<@NonNull List<UserWorkspaceResponse>> getMyWorkspaces(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        List<UserWorkspaceResponse> response = workspaceService.getMyWorkspaces(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    /**
     * Получить информацию о конкретном пространстве по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull WorkspaceResponse> getWorkspaceById(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        WorkspaceResponse response = workspaceService.getWorkspaceById(currentUser.getId(), id);
        return ResponseEntity.ok(response);
    }

    /**
     * Переименовать пространство (для OWNER и ADMIN)
     */
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull WorkspaceResponse> updateWorkspace(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateWorkspaceRequest request
    ) {
        WorkspaceResponse response = workspaceService.updateWorkspace(currentUser.getId(), id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Удалить пространство (только для OWNER)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteWorkspace(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        workspaceService.deleteWorkspace(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }
}