package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.TagEntity;
import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import com.gitlab.tirishin.temly.entities.WorkspacePermission;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.tags.TagRequest;
import com.gitlab.tirishin.temly.models.tags.TagResponse;
import com.gitlab.tirishin.temly.repo.TagRepository;
import com.gitlab.tirishin.temly.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.gitlab.tirishin.temly.exceptions.ErrorCode.TAG_NAME_TAKEN;
import static com.gitlab.tirishin.temly.exceptions.ErrorCode.TAG_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final WorkspaceRepository workspaceRepository;

    /**
     * Создать новый тег в текущем пространстве
     */
    @Transactional
    public TagResponse createTag(TagRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TAGS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        String normalizedName = request.name().trim();

        if (tagRepository.existsByWorkspaceIdAndNameIgnoreCase(workspaceId, normalizedName)) {
            throw new DuplicateResourceException(
                    TAG_NAME_TAKEN,
                    String.format("Tag with name '%s' already exists in workspace id=%d", normalizedName, workspaceId)
            );
        }

        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);

        TagEntity tag = TagEntity.builder()
                .workspace(workspaceProxy)
                .name(normalizedName)
                .color(request.color())
                .build();

        TagEntity saved = tagRepository.save(tag);
        return TagResponse.fromEntity(saved);
    }

    /**
     * Получить все теги текущего пространства (по алфавиту)
     */
    public List<TagResponse> getAllTags() {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        return tagRepository.findAllByWorkspaceIdOrderByNameAsc(workspaceId)
                .stream()
                .map(TagResponse::fromEntity)
                .toList();
    }

    /**
     * Получить тег по ID
     */
    public TagResponse getTagById(Long id) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TagEntity tag = findTagOrThrow(workspaceId, id);
        return TagResponse.fromEntity(tag);
    }

    /**
     * Редактировать тег (имя, цвет)
     */
    @Transactional
    public TagResponse updateTag(Long id, TagRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TAGS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TagEntity tag = findTagOrThrow(workspaceId, id);
        String newName = request.name().trim();

        // Проверяем на дубликат, только если имя действительно изменилось
        if (!tag.getName().equalsIgnoreCase(newName) &&
                tagRepository.existsByWorkspaceIdAndNameIgnoreCase(workspaceId, newName)) {
            throw new DuplicateResourceException(
                    TAG_NAME_TAKEN,
                    String.format("Tag with name '%s' already exists in workspace id=%d", newName, workspaceId)
            );
        }

        tag.setName(newName);
        tag.setColor(request.color());

        TagEntity updated = tagRepository.save(tag);
        return TagResponse.fromEntity(updated);
    }

    /**
     * Удалить тег из пространства
     */
    @Transactional
    public void deleteTag(Long id) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TAGS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        TagEntity tag = findTagOrThrow(workspaceId, id);
        tagRepository.delete(tag);
    }

    /**
     * Валидация и получение коллекции тегов по списку ID (для TimeEntryService).
     * Проверяет, что все переданные теги существуют и принадлежат текущему пространству.
     */
    public Set<TagEntity> resolveTags(Long workspaceId, Collection<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Collections.emptySet();
        }

        Set<Long> uniqueIds = new HashSet<>(tagIds);
        List<TagEntity> foundTags = tagRepository.findAllByIdInAndWorkspaceId(uniqueIds, workspaceId);

        if (foundTags.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException(
                    TAG_NOT_FOUND,
                    "One or more tag IDs do not exist in workspace id=" + workspaceId
            );
        }

        return new HashSet<>(foundTags);
    }

    public TagEntity findTagOrThrow(Long workspaceId, Long id) {
        return tagRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        TAG_NOT_FOUND,
                        String.format("Tag id=%d not found in workspace id=%d", id, workspaceId)
                ));
    }
}