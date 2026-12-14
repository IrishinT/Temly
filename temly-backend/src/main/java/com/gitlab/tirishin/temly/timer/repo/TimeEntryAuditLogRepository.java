package com.gitlab.tirishin.temly.timer.repo;

import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimeEntryAuditLogRepository extends JpaRepository<@NonNull TimeEntryAuditLogEntity, @NonNull Long> {

    @EntityGraph(attributePaths = "actor")
    Page<@NonNull TimeEntryAuditLogEntity> findAllByWorkspaceIdAndTimeEntryIdOrderByChangedAtDescIdDesc(
            Long workspaceId,
            Long timeEntryId,
            Pageable pageable
    );
}
