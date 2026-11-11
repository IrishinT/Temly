package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceTimeZoneResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class WorkspaceTimeZoneResolverIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private WorkspaceTimeZoneResolver resolver;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);
    }

    @Test
    void resolve_workspaceTimeZoneSet_winsOverRequestTimeZone() {
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .timeZone("Asia/Yekaterinburg")
                .build());

        assertThat(resolver.resolve(workspace.getId(), "Europe/Berlin")).isEqualTo("Asia/Yekaterinburg");
    }

    @Test
    void resolve_workspaceTimeZoneNotSet_usesRequestTimeZone() {
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .build());

        assertThat(resolver.resolve(workspace.getId(), "Europe/Berlin")).isEqualTo("Europe/Berlin");
    }
}
