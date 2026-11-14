package com.gitlab.tirishin.temly.workspace.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.workspace.invitation.dto.*;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceInvitationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Workspace Invitations", description = "Управление приглашениями в рабочее пространство")
@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
public class WorkspaceInvitationController {

    private final WorkspaceInvitationService invitationService;

    @Operation(
            summary = "Создать приглашение в воркспейс",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping
    public ResponseEntity<@NonNull CreateInvitationResponse> createInvitation(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody CreateInvitationRequest request
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        CreateInvitationResponse response = invitationService.createInvitation(currentUser.getId(), workspaceId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Получить список активных (ожидающих) приглашений воркспейса",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping
    public ResponseEntity<@NonNull List<WorkspaceInvitationResponse>> getPendingInvitations() {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        List<WorkspaceInvitationResponse> response = invitationService.getPendingInvitations(workspaceId);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Перевыпустить ссылку приглашения (ротация токена без отправки почты)",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping("/{id}/reissue")
    public ResponseEntity<@NonNull ReissueInvitationResponse> reissueInvitation(@PathVariable Long id) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ReissueInvitationResponse response = invitationService.reissueInvitation(workspaceId, id);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Отозвать приглашение (освобождает место в лимите)",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> revokeInvitation(@PathVariable Long id) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        invitationService.revokeInvitation(workspaceId, id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Публичное превью приглашения по токену из ссылки (без авторизации)")
    @GetMapping("/preview")
    public ResponseEntity<@NonNull InvitationPreviewResponse> previewInvitation(@RequestParam String token) {
        InvitationPreviewResponse response = invitationService.previewInvitation(token);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Принять приглашение и вступить в воркспейс (требует Bearer-токен)")
    @PostMapping("/accept")
    public ResponseEntity<@NonNull Void> acceptInvitation(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody AcceptInvitationRequest request
    ) {
        invitationService.acceptInvitation(currentUser.getId(), request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Отклонить приглашение (требует Bearer-токен)")
    @PostMapping("/decline")
    public ResponseEntity<@NonNull Void> declineInvitation(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody AcceptInvitationRequest request
    ) {
        invitationService.declineInvitation(currentUser.getId(), request);
        return ResponseEntity.noContent().build();
    }
}