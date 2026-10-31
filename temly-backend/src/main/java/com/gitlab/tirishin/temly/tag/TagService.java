package com.gitlab.tirishin.temly.tag;

import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.dto.TagRequest;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;
import com.gitlab.tirishin.temly.timer.service.TimeEntryService;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TAGS_LIMIT_REACHED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TAG_NAME_TAKEN;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TAG_NOT_FOUND;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TOO_MANY_TAGS;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final WorkspaceRepository workspaceRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;

    /**
     * Создать новый тег в текущем пространстве
     */
    @Transactional
    public TagResponse createTag(TagRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TAGS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        limitsService.requireBelow(limits.maxTagsPerWorkspace(),
                () -> tagRepository.countByWorkspaceId(workspaceId), TAGS_LIMIT_REACHED);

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

        limitsService.requireListWithin(limits.maxTagsPerEntry(), uniqueIds, TOO_MANY_TAGS);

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