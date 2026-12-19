package com.gitlab.tirishin.temly.projects.service;

import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.projects.dto.ProjectResponse;
import com.gitlab.tirishin.temly.projects.dto.UpdateProjectRequest;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceLockPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final ClientService clientService;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceLockPolicy workspaceLockPolicy;
    private final WorkspaceActivityLogService activityLogService;

    /**
     * Создать новый проект в текущем пространстве
     */
    @Transactional
    public ProjectResponse createProject(Long actorUserId, UpdateProjectRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.PROJECTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        limitsService.requireBelow(limits.maxProjectsPerWorkspace(),
                () -> projectRepository.countByWorkspaceId(workspaceId), PROJECTS_LIMIT_REACHED);

        String projectName = request.name().trim();

        if (projectRepository.existsByWorkspaceIdAndName(workspaceId, projectName)) {
            throw new DuplicateResourceException(
                    PROJECT_NAME_TAKEN,
                    "Project with name '" + projectName + "' already exists in workspace id=" + workspaceId
            );
        }

        // getReferenceById создает JPA-прокси без лишнего SELECT в таблицу users
        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);
        ClientEntity client = clientService.findClientOrThrow(workspaceId, request.clientId());

        ProjectEntity project = ProjectEntity.builder()
                .workspace(workspaceProxy)
                .name(projectName)
                .client(client)
                .isArchived(false)
                .build();

        ProjectEntity saved = projectRepository.save(project);
        activityLogService.record(
                workspaceId, actorUserId, WorkspaceActivityEventType.PROJECT_CREATED,
                WorkspaceActivitySubjectType.PROJECT, saved.getId(), Map.of("name", saved.getName())
        );
        return ProjectResponse.fromEntity(saved);
    }

    /**
     * Получить список проектов текущего пространства.
     * @param includeArchived если false — возвращает только активные проекты неархивных клиентов
     */
    public List<ProjectResponse> getAllProjects(boolean includeArchived) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        List<ProjectEntity> projects;
        if (includeArchived) {
            projects = projectRepository.findAllByWorkspaceIdOrderByNameAsc(workspaceId);
        } else {
            projects = projectRepository.findAllActiveByWorkspaceId(workspaceId);
        }

        return projects.stream()
                .map(ProjectResponse::fromEntity)
                .toList();
    }

    /**
     * Получить проект по ID с проверкой прав владения
     */
    public ProjectResponse getProjectById(Long projectId) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        return ProjectResponse.fromEntity(project);
    }

    /**
     * Переименовать проект в текущем пространстве
     */
    @Transactional
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.PROJECTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        String newName = request.name().trim();

        if (!project.getName().equalsIgnoreCase(newName) && projectRepository.existsByWorkspaceIdAndName(workspaceId, newName)) {
            throw new DuplicateResourceException(
                    PROJECT_NAME_TAKEN,
                    "Project with name '" + newName + "' already exists in workspace id=" + workspaceId
            );
        }

        ClientEntity client = clientService.findClientOrThrow(workspaceId, request.clientId());

        project.setName(newName);
        project.setClient(client);

        ProjectEntity updated = projectRepository.save(project);
        return ProjectResponse.fromEntity(updated);
    }

    /**
     * Закинуть в архив / разархивировать
     * */
    @Transactional
    public ProjectResponse toggleArchive(Long projectId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.PROJECTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);

        project.setArchived(!project.isArchived());
        ProjectEntity updated = projectRepository.save(project);
        return ProjectResponse.fromEntity(updated);
    }

    /**
     * Удалить проект в текущем пространстве
     */
    @Transactional
    public void deleteProject(Long projectId, Long actorUserId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.PROJECTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        workspaceLockPolicy.requireProjectDeletionAllowed(workspaceId);

        ProjectEntity project = findProjectOrThrow(workspaceId, projectId);
        activityLogService.record(
                workspaceId, actorUserId, WorkspaceActivityEventType.PROJECT_DELETED,
                WorkspaceActivitySubjectType.PROJECT, project.getId(), Map.of("name", project.getName())
        );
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
