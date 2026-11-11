package com.gitlab.tirishin.temly.workspace.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.workspace.dto.CreateWorkspaceRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateWorkspaceRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateWorkspaceSettingsRequest;
import com.gitlab.tirishin.temly.workspace.dto.UserWorkspaceResponse;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceResponse;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceSettingsResponse;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceService;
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
     * Получить настройки пространства: реквизиты компании и валюту
     */
    @GetMapping("/{id}/settings")
    public ResponseEntity<@NonNull WorkspaceSettingsResponse> getSettings(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        WorkspaceSettingsResponse response = workspaceService.getSettings(currentUser.getId(), id);
        return ResponseEntity.ok(response);
    }

    /**
     * Заменить настройки пространства (для OWNER и ADMIN)
     */
    @PutMapping("/{id}/settings")
    public ResponseEntity<@NonNull WorkspaceSettingsResponse> updateSettings(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateWorkspaceSettingsRequest request
    ) {
        WorkspaceSettingsResponse response = workspaceService.updateSettings(currentUser.getId(), id, request);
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