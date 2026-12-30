package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.TagService;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchUpdateEntriesRequest;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityLogEvent;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceLockPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.BATCH_TOO_LARGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ENTRY_NOT_FOUND;

/**
 * Пакетное удаление и обновление записей времени.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeEntryBatchService {

    private final TimeEntryRepository timeEntryRepository;
    private final TagService tagService;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceLockPolicy workspaceLockPolicy;
    private final TimeEntryRules rules;
    private final TimeEntryAccess access;
    private final TimeEntryAuditService auditService;
    private final WorkspaceActivityLogService activityLogService;

    /**
     * Пакетное удаление записей времени. Чужие id без права TIME_ENTRIES_MANAGE_ALL молча пропускаются
     */
    @Transactional
    public void batchDelete(Long userId, List<Long> ids) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Set<Long> uniqueIds = new HashSet<>(ids);

        limitsService.requireListWithin(limits.maxBatchSize(), uniqueIds, BATCH_TOO_LARGE);

        List<TimeEntryEntity> entries = access.findEntriesForBatch(workspaceId, userId, uniqueIds);
        if (entries.isEmpty()) {
            return;
        }

        workspaceLockPolicy.requireEntriesEditable(
                workspaceId, entries.stream().map(TimeEntryEntity::getOriginalStartTime).toList()
        );

        entries.forEach(entry -> auditService.recordDeleted(entry, userId));
        activityLogService.recordBatch(entries.stream()
                .map(entry -> new WorkspaceActivityLogEvent(
                        workspaceId,
                        userId,
                        WorkspaceActivityEventType.TIME_ENTRY_DELETED,
                        WorkspaceActivitySubjectType.TIME_ENTRY,
                        entry.getId(),
                        TimeEntryActivityDetails.snapshot(entry)
                ))
                .toList());
        // JPA корректно удалит связи в join-таблице time_entry_tags
        timeEntryRepository.deleteAll(entries);
    }

    /**
     * Пакетное обновление описания, проекта и тегов
     */
    @Transactional
    public List<TimeEntryResponse> batchUpdate(Long userId, BatchUpdateEntriesRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_TRACK);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Set<Long> uniqueIds = new HashSet<>(request.ids());

        limitsService.requireListWithin(limits.maxBatchSize(), uniqueIds, BATCH_TOO_LARGE);

        List<TimeEntryEntity> entries = access.findEntriesForBatch(workspaceId, userId, uniqueIds);
        if (entries.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException(
                    TIME_ENTRY_NOT_FOUND,
                    "One or more time entry IDs not found or access denied in workspace id=" + workspaceId
            );
        }

        workspaceLockPolicy.requireEntriesEditable(
                workspaceId, entries.stream().map(TimeEntryEntity::getOriginalStartTime).toList()
        );

        var beforeByEntryId = entries.stream()
                .collect(Collectors.toMap(TimeEntryEntity::getId, auditService::snapshot));

        // Проект: назначаем, отвязываем или не трогаем
        boolean shouldUpdateProject = false;
        ProjectEntity targetProject = null;
        if (Boolean.TRUE.equals(request.clearProject())) {
            shouldUpdateProject = true;
        } else if (request.projectId() != null) {
            shouldUpdateProject = true;
            targetProject = rules.resolveProject(workspaceId, request.projectId());
        }

        // Описание меняем только если передано не-null
        boolean shouldUpdateDescription = request.description() != null;

        // Теги: null = не трогать, [] = очистить, [id, ...] = заменить
        boolean shouldUpdateTags = request.tagIds() != null;
        Set<TagEntity> targetTags = Collections.emptySet();
        if (shouldUpdateTags && !request.tagIds().isEmpty()) {
            targetTags = tagService.resolveTags(workspaceId, request.tagIds());
        }

        Long targetProjectId = targetProject == null ? null : targetProject.getId();
        for (TimeEntryEntity entry : entries) {
            if (shouldUpdateProject) {
                Long currentProjectId = entry.getProject() == null ? null : entry.getProject().getId();
                if (!Objects.equals(currentProjectId, targetProjectId)) {
                    limitsService.requireEntryUnlocked(entry.getOriginalStartTime());
                    entry.setProject(targetProject);
                }
            }
            if (shouldUpdateDescription) {
                entry.setDescription(request.description());
            }
            if (shouldUpdateTags) {
                entry.setTags(new HashSet<>(targetTags));
            }
        }

        if (shouldUpdateDescription || shouldUpdateProject || shouldUpdateTags) {
            entries.forEach(entry -> access.markUpdated(entry, userId));
        }

        List<TimeEntryEntity> savedEntries = timeEntryRepository.saveAll(entries);
        savedEntries.forEach(entry -> auditService.recordUpdated(entry, userId, beforeByEntryId.get(entry.getId())));
        return savedEntries.stream()
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }
}
