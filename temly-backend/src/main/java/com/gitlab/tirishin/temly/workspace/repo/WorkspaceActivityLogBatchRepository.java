package com.gitlab.tirishin.temly.workspace.repo;

import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityLogEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class WorkspaceActivityLogBatchRepository {

    private static final String INSERT_SQL = """
            INSERT INTO workspace_activity_log
                (workspace_id, actor_user_id, event_type, subject_type, subject_id, details)
            SELECT "workspaceId", "actorUserId", "eventType", "subjectType", "subjectId", details
            FROM jsonb_to_recordset(?::jsonb) AS events(
                "workspaceId" bigint,
                "actorUserId" bigint,
                "eventType" text,
                "subjectType" text,
                "subjectId" bigint,
                details jsonb
            )
            """;

    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public void insertBatch(List<WorkspaceActivityLogEvent> events) {
        if (events.isEmpty()) {
            return;
        }
        jdbcTemplate.update(INSERT_SQL, jsonMapper.writeValueAsString(events));
    }
}
