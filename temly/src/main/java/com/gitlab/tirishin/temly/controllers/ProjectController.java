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

    @PostMapping
    public ResponseEntity<@NonNull ProjectResponse> createProject(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        ProjectResponse response = projectService.createProject(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<@NonNull List<ProjectResponse>> getAllProjects(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        List<ProjectResponse> response = projectService.getAllProjects(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<@NonNull ProjectResponse> getProjectById(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        ProjectResponse response = projectService.getProjectById(currentUser.getId(), id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<@NonNull ProjectResponse> updateProject(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        ProjectResponse response = projectService.updateProject(currentUser.getId(), id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteProject(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        projectService.deleteProject(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }

}
