package com.gitlab.tirishin.temly.workspace.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.workspace.dto.AddMemberRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateMemberRoleRequest;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceMemberResponse;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
public class WorkspaceMemberController {

    private final WorkspaceMemberService workspaceMemberService;

    /**
     * Прямое добавление участника по email в текущее пространство
     */
    @Operation(
            summary = "Прямое добавление участника по email в текущее пространство",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping
    public ResponseEntity<@NonNull WorkspaceMemberResponse> addMember(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody AddMemberRequest request
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceMemberResponse response = workspaceMemberService.addMember(currentUser.getId(), workspaceId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить список всех участников текущего пространства
     */
    @Operation(
            summary = "Получить список всех участников текущего пространства",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping
    public ResponseEntity<@NonNull List<WorkspaceMemberResponse>> getWorkspaceMembers(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        List<WorkspaceMemberResponse> response = workspaceMemberService.getWorkspaceMembers(currentUser.getId(), workspaceId);
        return ResponseEntity.ok(response);
    }

    /**
     * Изменить роль участника
     */
    @Operation(
            summary = "Изменить роль участника",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PatchMapping("/{userId}/role")
    public ResponseEntity<@NonNull WorkspaceMemberResponse> updateMemberRole(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateMemberRoleRequest request
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceMemberResponse response = workspaceMemberService.updateMemberRole(currentUser.getId(), workspaceId, userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Передать права владения пространством (Transfer Ownership)
     */
    @Operation(
            summary = "Передать права владения пространством",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping("/{userId}/transfer-ownership")
    public ResponseEntity<@NonNull WorkspaceMemberResponse> transferOwnership(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long userId
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        WorkspaceMemberResponse response = workspaceMemberService.transferOwnership(currentUser.getId(), workspaceId, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Удалить участника из текущего пространства или выйти самому
     */
    @Operation(
            summary = "Удалить участника из текущего пространства или выйти самому",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @DeleteMapping("/{userId}")
    public ResponseEntity<@NonNull Void> removeMember(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long userId
    ) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        workspaceMemberService.removeMember(currentUser.getId(), workspaceId, userId);
        return ResponseEntity.noContent().build();
    }
}