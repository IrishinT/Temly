package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.dto.projects.ProjectResponse;
import com.gitlab.tirishin.temly.models.dto.projects.UpdateProjectRequest;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.ProjectService;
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
    @PostMapping
    public ResponseEntity<@NonNull ProjectResponse> createProject(
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        ProjectResponse response = projectService.createProject(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить список всех проектов текущего пространства
     */
    @GetMapping
    public ResponseEntity<@NonNull List<ProjectResponse>> getAllProjects() {
        List<ProjectResponse> response = projectService.getAllProjects();
        return ResponseEntity.ok(response);
    }

    /**
     * Получить проект по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull ProjectResponse> getProjectById(@PathVariable Long id) {
        ProjectResponse response = projectService.getProjectById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Переименовать проект
     */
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
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

}
