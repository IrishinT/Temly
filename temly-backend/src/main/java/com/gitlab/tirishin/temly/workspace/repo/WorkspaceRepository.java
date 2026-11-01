package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkspaceRepository extends JpaRepository<@NonNull WorkspaceEntity, @NonNull Long> {

    /**
     * Количество рабочих пространств на сервере, кроме личных.
     */
    long countByIsPersonalFalse();

}
