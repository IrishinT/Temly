package com.gitlab.tirishin.temly.repo;

import com.gitlab.tirishin.temly.entities.WorkspaceEntity;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkspaceRepository extends JpaRepository<@NonNull WorkspaceEntity, @NonNull Long> {

}
