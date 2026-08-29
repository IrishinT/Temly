package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.projects.ProjectResponse;
import com.gitlab.tirishin.temly.models.dto.projects.UpdateProjectRequest;
import com.gitlab.tirishin.temly.repo.ProjectRepository;
import com.gitlab.tirishin.temly.repo.UserRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;

    /**
     * Создать новый проект в текущем пространстве
     */
    @Transactional
    public ProjectResponse createProject(UpdateProjectRequest request) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        String projectName = request.name().trim();

        if (projectRepository.existsByWorkspaceIdAndName(workspaceId, projectName)) {
            throw new DuplicateResourceException(
                    PROJECT_NAME_TAKEN,
                    "Project with name '" + projectName + "' already exists in workspace id=" + workspaceId
            );
        }

        // getReferenceById создает JPA-прокси без лишнего SELECT в таблицу users
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);

        ProjectEntity project = ProjectEntity.builder()
                .workspace(workspaceProxy)
                .name(projectName)
                .build();

        ProjectEntity saved = projectRepository.save(project);
        return ProjectResponse.fromEntity(saved);
    }

    /**
     * Получить список всех проектов текущего пространства
     */
    public List<ProjectResponse> getAllProjects() {
        Long workspaceId = WorkspaceContextHolder.getWorkspaceId();
        return projectRepository.findAllByWorkspaceId(workspaceId)
                .stream()
                .map(ProjectResponse::fromEntity)
                .toList();
    }

    /**
     * Получить проект по ID с проверкой прав владения
     */
    public ProjectResponse getProjectById(Long projectId) {
        Long workspaceId = WorkspaceContextHolder.getWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        return ProjectResponse.fromEntity(project);
    }

    /**
     * Переименовать проект в текущем пространстве
     */
    @Transactional
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        Long workspaceId = WorkspaceContextHolder.getWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        String newName = request.name().trim();

        // Проверяем уникальность, только если имя действительно меняется
        if (!project.getName().equals(newName) && projectRepository.existsByWorkspaceIdAndName(workspaceId, newName)) {
            throw new DuplicateResourceException(
                    PROJECT_NAME_TAKEN,
                    "Project with name '" + newName + "' already exists in workspace id=" + workspaceId
            );
        }

        project.setName(newName);
        ProjectEntity updated = projectRepository.save(project);
        return ProjectResponse.fromEntity(updated);
    }

    /**
     * Удалить проект в текущем пространстве
     */
    @Transactional
    public void deleteProject(Long projectId) {
        Long workspaceId = WorkspaceContextHolder.getWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        projectRepository.delete(project);
    }


    /**
     * Вспомогательный приватный метод для безопасного поиска
     */
    private ProjectEntity findProjectOrThrow(Long workspaceId, Long projectId) {
        return projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PROJECT_NOT_FOUND,
                        String.format("Project not found with id=%d in workspace id=%d", projectId, workspaceId)
                ));
    }

}
