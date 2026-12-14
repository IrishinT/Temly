package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditAction;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryChanges;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryFieldChange;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryAuditResponse;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryAuditLogRepository;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TimeEntryAuditService {

    private final TimeEntryAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<TimeEntryAuditResponse> getHistory(Long timeEntryId, Pageable pageable) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.TIME_ENTRY_AUDIT_VIEW);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        Pageable boundedPageable = PageRequest.of(
                pageable.getPageNumber(), Math.min(pageable.getPageSize(), 10), pageable.getSort()
        );
        return auditLogRepository
                .findAllByWorkspaceIdAndTimeEntryIdOrderByChangedAtDescIdDesc(workspaceId, timeEntryId, boundedPageable)
                .map(TimeEntryAuditResponse::fromEntity);
    }

    public Snapshot snapshot(TimeEntryEntity entry) {
        Long projectId = entry.getProject() != null ? entry.getProject().getId() : null;
        List<Long> tagIds = entry.getTags().stream()
                .map(TagEntity::getId)
                .sorted()
                .toList();

        return new Snapshot(
                entry.getDescription(),
                projectId,
                entry.getStartTime().toString(),
                entry.getEndTime() != null ? entry.getEndTime().toString() : null,
                entry.getDuration(),
                tagIds
        );
    }

    @Transactional
    public void recordCreated(TimeEntryEntity entry, Long actorUserId) {
        recordCreated(entry, actorUserId, TimeEntryAuditAction.CREATED);
    }

    @Transactional
    public void recordTimerStarted(TimeEntryEntity entry, Long actorUserId) {
        recordCreated(entry, actorUserId, TimeEntryAuditAction.TIMER_STARTED);
    }

    private void recordCreated(TimeEntryEntity entry, Long actorUserId, TimeEntryAuditAction action) {
        Snapshot values = snapshot(entry);
        TimeEntryChanges changes = new TimeEntryChanges(
                change(null, values.description()),
                change(null, values.projectId()),
                change(null, values.startTime()),
                change(null, values.endTime()),
                change(null, values.duration()),
                change(null, values.tagIds())
        );
        save(entry, actorUserId, action, changes);
    }

    @Transactional
    public void recordUpdated(TimeEntryEntity entry, Long actorUserId, Snapshot before) {
        Snapshot after = snapshot(entry);
        TimeEntryChanges changes = new TimeEntryChanges(
                changed(before.description(), after.description()),
                changed(before.projectId(), after.projectId()),
                changed(before.startTime(), after.startTime()),
                changed(before.endTime(), after.endTime()),
                changed(before.duration(), after.duration()),
                changed(before.tagIds(), after.tagIds())
        );
        if (hasChanges(changes)) {
            save(entry, actorUserId, TimeEntryAuditAction.UPDATED, changes);
        }
    }

    @Transactional
    public void recordDeleted(TimeEntryEntity entry, Long actorUserId) {
        Snapshot values = snapshot(entry);
        TimeEntryChanges changes = new TimeEntryChanges(
                change(values.description(), null),
                change(values.projectId(), null),
                change(values.startTime(), null),
                change(values.endTime(), null),
                change(values.duration(), null),
                change(values.tagIds(), null)
        );
        save(entry, actorUserId, TimeEntryAuditAction.DELETED, changes);
    }

    @Transactional
    public void recordTimerStopped(TimeEntryEntity entry, Long actorUserId, Snapshot before) {
        Snapshot after = snapshot(entry);
        TimeEntryChanges changes = new TimeEntryChanges(
                null,
                null,
                changed(before.startTime(), after.startTime()),
                changed(before.endTime(), after.endTime()),
                changed(before.duration(), after.duration()),
                null
        );
        save(entry, actorUserId, TimeEntryAuditAction.TIMER_STOPPED, changes);
    }

    private void save(
            TimeEntryEntity entry,
            Long actorUserId,
            TimeEntryAuditAction action,
            TimeEntryChanges changes
    ) {
        auditLogRepository.save(TimeEntryAuditLogEntity.builder()
                .workspace(entry.getWorkspace())
                .timeEntryId(entry.getId())
                .actor(userRepository.getReferenceById(actorUserId))
                .action(action)
                .changedAt(Instant.now())
                .changes(changes)
                .build());
    }

    private static TimeEntryFieldChange changed(Object oldValue, Object newValue) {
        return Objects.equals(oldValue, newValue) ? null : change(oldValue, newValue);
    }

    private static TimeEntryFieldChange change(Object oldValue, Object newValue) {
        return new TimeEntryFieldChange(oldValue, newValue);
    }

    private static boolean hasChanges(TimeEntryChanges changes) {
        return changes.description() != null
                || changes.projectId() != null
                || changes.startTime() != null
                || changes.endTime() != null
                || changes.duration() != null
                || changes.tagIds() != null;
    }

    public record Snapshot(
            String description,
            Long projectId,
            String startTime,
            String endTime,
            Long duration,
            List<Long> tagIds
    ) {}
}
