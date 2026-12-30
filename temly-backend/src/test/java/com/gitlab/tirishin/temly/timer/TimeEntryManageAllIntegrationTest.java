package com.gitlab.tirishin.temly.timer;

import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditAction;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryAuditLogEntity;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryAuditLogRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_LOCKED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ENTRY_START_SHIFT_TOO_LARGE;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ENTRY_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TimeEntryManageAllIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Autowired
    private TimeEntryRepository timeEntryRepository;
    @Autowired
    private TimeEntryAuditLogRepository auditLogRepository;

    private WorkspaceEntity workspace;
    private UserEntity admin;
    private UserEntity member;
    private UserEntity manager;
    private String adminToken;
    private String memberToken;
    private String managerToken;
    private TimeEntryEntity memberEntryFirst;
    private TimeEntryEntity memberEntrySecond;
    private TimeEntryEntity memberRunningEntry;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Team")
                .isPersonal(false)
                .build());

        admin = createMember("admin@company.ru", WorkspaceRole.ADMIN);
        member = createMember("member@company.ru", WorkspaceRole.MEMBER);
        manager = createMember("manager@company.ru", WorkspaceRole.MANAGER);

        adminToken = tokenOf(admin);
        memberToken = tokenOf(member);
        managerToken = tokenOf(manager);

        Instant twoDaysAgo = Instant.now().truncatedTo(ChronoUnit.SECONDS).minus(2, ChronoUnit.DAYS);
        memberEntryFirst = finishedEntry(member, twoDaysAgo);
        memberEntrySecond = finishedEntry(member, twoDaysAgo.plus(2, ChronoUnit.HOURS));
        memberRunningEntry = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace)
                .user(member)
                .description("Идёт таймер")
                .startTime(Instant.now().minus(1, ChronoUnit.HOURS))
                .build());
    }

    @Test
    void adminEdit_foreignFinishedEntry_savesAudit() throws Exception {
        mockMvc.perform(put("/api/v1/timer/{id}", memberEntryFirst.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Исправлено админом"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Исправлено админом"))
                .andExpect(jsonPath("$.updatedById").value(admin.getId()))
                .andExpect(jsonPath("$.updatedByName").value("Иван Петров"));

        TimeEntryEntity saved = timeEntryRepository.findById(memberEntryFirst.getId()).orElseThrow();
        assertThat(saved.getUpdatedBy().getId()).isEqualTo(admin.getId());
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void editingStart_allows24HoursInBothDirectionsAndRejectsOneSecondMore() throws Exception {
        Instant original = memberEntryFirst.getOriginalStartTime();
        for (int direction : List.of(-1, 1)) {
            Instant boundary = original.plus(direction * 24L, ChronoUnit.HOURS);
            moveEntry(memberEntryFirst, boundary).andExpect(status().isOk());
            moveEntry(memberEntryFirst, boundary.plusSeconds(direction))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ENTRY_START_SHIFT_TOO_LARGE));
        }
    }

    @Test
    void repeatedMoves_cannotExtendTheWindowFromTheOriginalStart() throws Exception {
        Instant original = memberEntryFirst.getOriginalStartTime();
        Instant firstMove = original.plus(12, ChronoUnit.HOURS);
        moveEntry(memberEntryFirst, firstMove).andExpect(status().isOk());
        moveEntry(memberEntryFirst, firstMove.plus(13, ChronoUnit.HOURS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ENTRY_START_SHIFT_TOO_LARGE));

        TimeEntryEntity saved = timeEntryRepository.findById(memberEntryFirst.getId()).orElseThrow();
        assertThat(saved.getStartTime()).isEqualTo(firstMove);
        assertThat(saved.getOriginalStartTime()).isEqualTo(original);
        assertThat(auditFor(saved.getId())).hasSize(1);
    }

    @Test
    void editingStart_usesOriginalStartForTheBackdateLock() throws Exception {
        TimeEntryEntity old = finishedEntry(member, Instant.now().minus(30, ChronoUnit.DAYS).minus(1, ChronoUnit.HOURS));
        old.setStartTime(old.getStartTime().plus(2, ChronoUnit.HOURS));
        old.setEndTime(old.getStartTime().plus(1, ChronoUnit.HOURS));
        timeEntryRepository.save(old);

        moveEntry(old, old.getStartTime().plus(1, ChronoUnit.HOURS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ENTRY_LOCKED));
    }

    @Test
    void foreignEntry_isForbiddenForMembersAndRunningTimersOfOthers() throws Exception {
        TimeEntryEntity managerEntry = finishedEntry(manager, Instant.now().minus(2, ChronoUnit.DAYS));

        mockMvc.perform(put("/api/v1/timer/{id}", managerEntry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Попытка участника"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ACCESS_DENIED));

        mockMvc.perform(put("/api/v1/timer/{id}", memberRunningEntry.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Правка идущего таймера"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ACCESS_DENIED));
    }

    @Test
    void adminBatchUpdate_foreignIds_updatesAndRejectsIdsOutsideWorkspace() throws Exception {
        WorkspaceEntity otherWorkspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Other")
                .isPersonal(false)
                .build());
        TimeEntryEntity foreignWorkspaceEntry = timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(otherWorkspace)
                .user(member)
                .description("Чужое пространство")
                .startTime(Instant.now().minus(2, ChronoUnit.DAYS))
                .endTime(Instant.now().minus(2, ChronoUnit.DAYS).plus(1, ChronoUnit.HOURS))
                .duration(3600L)
                .build());

        mockMvc.perform(patch("/api/v1/timer/batch-update")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ids":[%d,%d],"description":"Пакетная правка"}
                                """.formatted(memberEntryFirst.getId(), memberEntrySecond.getId())))
                .andExpect(status().isOk());

        TimeEntryEntity saved = timeEntryRepository.findById(memberEntrySecond.getId()).orElseThrow();
        assertThat(saved.getDescription()).isEqualTo("Пакетная правка");

        mockMvc.perform(patch("/api/v1/timer/batch-update")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ids":[%d,%d],"description":"Не должно примениться"}
                                """.formatted(memberEntryFirst.getId(), foreignWorkspaceEntry.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(TIME_ENTRY_NOT_FOUND));
    }

    @Test
    void batchUpdateRecordsAuditForEachChangedEntry() throws Exception {
        mockMvc.perform(patch("/api/v1/timer/batch-update")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[%d,%d],\"description\":\"Batch edit\"}"
                                .formatted(memberEntryFirst.getId(), memberEntrySecond.getId())))
                .andExpect(status().isOk());

        assertThat(auditFor(memberEntryFirst.getId())).singleElement()
                .extracting(TimeEntryAuditLogEntity::getAction).isEqualTo(TimeEntryAuditAction.UPDATED);
        assertThat(auditFor(memberEntrySecond.getId())).singleElement()
                .extracting(TimeEntryAuditLogEntity::getAction).isEqualTo(TimeEntryAuditAction.UPDATED);
    }

    @Test
    void batchDeleteKeepsAuditAfterRemovingEntries() throws Exception {
        mockMvc.perform(post("/api/v1/timer/batch-delete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[%d,%d]}".formatted(
                                memberEntryFirst.getId(), memberEntrySecond.getId())))
                .andExpect(status().isNoContent());

        assertThat(timeEntryRepository.findById(memberEntryFirst.getId())).isEmpty();
        assertThat(timeEntryRepository.findById(memberEntrySecond.getId())).isEmpty();
        assertThat(auditFor(memberEntryFirst.getId())).singleElement()
                .extracting(TimeEntryAuditLogEntity::getAction).isEqualTo(TimeEntryAuditAction.DELETED);
        assertThat(auditFor(memberEntrySecond.getId())).singleElement()
                .extracting(TimeEntryAuditLogEntity::getAction).isEqualTo(TimeEntryAuditAction.DELETED);
    }

    @Test
    void entriesPage_isVisibleToReportViewersOnly() throws Exception {
        String body = """
                {"from":"%s","to":"%s","page":0,"size":1}
                """.formatted(
                Instant.now().minus(7, ChronoUnit.DAYS),
                Instant.now());

        mockMvc.perform(post("/api/v1/reports/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/reports/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    private UserEntity createMember(String email, WorkspaceRole role) {
        UserEntity user = userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(role)
                .build());
        return user;
    }

    private String tokenOf(UserEntity user) {
        return jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }

    private ResultActions moveEntry(TimeEntryEntity entry, Instant start) throws Exception {
        return mockMvc.perform(put("/api/v1/timer/{id}", entry.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspace.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"startTime":"%s","endTime":"%s"}
                        """.formatted(start, start.plus(1, ChronoUnit.HOURS))));
    }

    private TimeEntryEntity finishedEntry(UserEntity user, Instant start) {
        return timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace)
                .user(user)
                .description("Старое описание")
                .startTime(start)
                .endTime(start.plus(1, ChronoUnit.HOURS))
                .duration(3600L)
                .build());
    }

    private List<TimeEntryAuditLogEntity> auditFor(Long entryId) {
        return auditLogRepository.findAllByWorkspaceIdAndTimeEntryIdOrderByChangedAtDescIdDesc(
                workspace.getId(), entryId, PageRequest.of(0, 10)).getContent();
    }
}
