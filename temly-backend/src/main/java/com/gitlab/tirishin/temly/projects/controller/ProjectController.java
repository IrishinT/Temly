package com.gitlab.tirishin.temly.projects.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.projects.dto.ProjectResponse;
import com.gitlab.tirishin.temly.projects.dto.UpdateProjectRequest;
import com.gitlab.tirishin.temly.projects.service.ProjectService;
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
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    /**
     * Создать проект в текущем пространстве
     */
    @Operation(
            summary = "Создать проект в текущем пространстве",
            description = "Возвращает объект созданного проекта",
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
    public ResponseEntity<@NonNull ProjectResponse> createProject(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        ProjectResponse response = projectService.createProject(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить список всех проектов текущего пространства
     */
    @Operation(
            summary = "Получить список проектов текущего пространства",
            description = "По умолчанию возвращает только активные проекты неархивных клиентов (для таймера). " +
                    "С флагом includeArchived=true возвращает все проекты.",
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
    public ResponseEntity<@NonNull List<ProjectResponse>> getAllProjects(
            @RequestParam(required = false, defaultValue = "false") boolean includeArchived
    ) {
        List<ProjectResponse> response = projectService.getAllProjects(includeArchived);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить проект по ID
     */
    @Operation(
            summary = "Получить проект по ID",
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
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull ProjectResponse> getProjectById(@PathVariable Long id) {
        ProjectResponse response = projectService.getProjectById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Переименовать проект
     */
    @Operation(
            summary = "Переименовать проект",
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
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull ProjectResponse> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        ProjectResponse response = projectService.updateProject(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Удалить проект
     */
    @Operation(
            summary = "Удалить проект",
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
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteProject(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        projectService.deleteProject(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Архивировать / Разархивировать проект",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            required = true,
                            in = ParameterIn.HEADER,
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PatchMapping("/{id}/archive")
    public ResponseEntity<@NonNull ProjectResponse> toggleArchive(@PathVariable Long id) {
        ProjectResponse response = projectService.toggleArchive(id);
        return ResponseEntity.ok(response);
    }

}
