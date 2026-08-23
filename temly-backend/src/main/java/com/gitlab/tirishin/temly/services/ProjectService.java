package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.projects.ProjectResponse;
import com.gitlab.tirishin.temly.models.dto.projects.UpdateProjectRequest;
import com.gitlab.tirishin.temly.repo.ProjectRepository;
import com.gitlab.tirishin.temly.repo.UserRepository;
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
    private final UserRepository userRepository;

    /**
     * Создать новый проект
     */
    @Transactional
    public ProjectResponse createProject(Long userId, UpdateProjectRequest request) {
        String projectName = request.name().trim();

        if (projectRepository.existsByUserIdAndName(userId, projectName)) {
            throw new DuplicateResourceException(PROJECT_NAME_TAKEN,
                    "Project with name '" + projectName + "' already exists"
            );
        }

        // getReferenceById создает JPA-прокси без лишнего SELECT в таблицу users
        UserEntity userProxy = userRepository.getReferenceById(userId);

        ProjectEntity project = ProjectEntity.builder()
                .user(userProxy)
                .name(projectName)
                .build();

        ProjectEntity saved = projectRepository.save(project);
        return ProjectResponse.fromEntity(saved);
    }

    /**
     * Получить список всех проектов текущего пользователя
     */
    public List<ProjectResponse> getAllProjects(Long userId) {
        return projectRepository.findAllByUserId(userId)
                .stream()
                .map(ProjectResponse::fromEntity)
                .toList();
    }

    /**
     * Получить проект по ID с проверкой прав владения
     */
    public ProjectResponse getProjectById(Long userId, Long projectId) {
        ProjectEntity project = findProjectOrThrow(userId, projectId);
        return ProjectResponse.fromEntity(project);
    }

    /**
     * Переименовать проект
     */
    @Transactional
    public ProjectResponse updateProject(Long userId, Long projectId, UpdateProjectRequest request) {
        ProjectEntity project = findProjectOrThrow(userId, projectId);
        String newName = request.name().trim();

        // Проверка: не занято ли имя другим проектом юзера
        if (projectRepository.existsByUserIdAndName(userId, newName)) {
            throw new DuplicateResourceException(PROJECT_NAME_TAKEN,
                    "Project with name '" + newName + "' already exists"
            );
        }

        project.setName(newName);

        ProjectEntity updated = projectRepository.save(project);
        return ProjectResponse.fromEntity(updated);
    }

    /**
     * Удалить проект
     */
    @Transactional
    public void deleteProject(Long userId, Long projectId) {
        ProjectEntity project = findProjectOrThrow(userId, projectId);
        projectRepository.delete(project);
    }


    /**
     * Вспомогательный приватный метод для безопасного поиска
     */
    private ProjectEntity findProjectOrThrow(Long userId, Long projectId) {
        return projectRepository.findByIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(PROJECT_NOT_FOUND,
                        "Project not found with id: " + projectId
                ));
    }

}
