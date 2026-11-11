package com.gitlab.tirishin.temly.analytics;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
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
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.HOURLY_RATE_NOT_SET;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.INVOICE_CLIENT_REQUIRED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ReportInvoiceEstimateIntegrationTest {

    private static final String WORKSPACE_HEADER = "X-Workspace-Id";
    private static final String XLSX_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String ESTIMATE_URL = "/api/v1/reports/invoice-estimate/excel";
    private static final String SUMMARY_URL = "/api/v1/reports/summary";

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
    private ClientRepository clientRepository;
    @Autowired
    private ProjectRepository projectRepository;

    private WorkspaceEntity workspace;
    private ClientEntity client;
    private ProjectEntity project;
    private UserEntity admin;
    private UserEntity member;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .hourlyRate(new BigDecimal("1500.00"))
                .build());

        client = clientRepository.save(ClientEntity.builder()
                .workspace(workspace)
                .name("Acme")
                .color(PaletteColor.values()[0])
                .build());

        project = projectRepository.save(ProjectEntity.builder()
                .workspace(workspace)
                .client(client)
                .name("Сайт")
                .build());

        admin = saveUser("admin@company.ru");
        member = saveUser("member@company.ru");
        saveMembership(admin, WorkspaceRole.ADMIN);
        saveMembership(member, WorkspaceRole.MEMBER);
    }

    @Test
    void invoiceEstimate_memberWithoutReportAccess_isForbidden() throws Exception {
        mockMvc.perform(post(ESTIMATE_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(member))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estimateJson(client.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ACCESS_DENIED));
    }

    @Test
    void invoiceEstimate_withoutClient_returnsBadRequest() throws Exception {
        mockMvc.perform(post(ESTIMATE_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estimateJsonWithoutClient()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(INVOICE_CLIENT_REQUIRED));
    }

    @Test
    void invoiceEstimate_withTwoClients_returnsBadRequest() throws Exception {
        ClientEntity second = clientRepository.save(ClientEntity.builder()
                .workspace(workspace)
                .name("Beta")
                .color(PaletteColor.values()[0])
                .build());

        mockMvc.perform(post(ESTIMATE_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estimateJson(client.getId(), second.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(INVOICE_CLIENT_REQUIRED));
    }

    @Test
    void invoiceEstimate_withRate_returnsExcelFile() throws Exception {
        saveEntry(project);

        byte[] body = mockMvc.perform(post(ESTIMATE_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estimateJson(client.getId())))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"invoice-estimate.xlsx\""))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, XLSX_CONTENT_TYPE))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(body).isNotEmpty();
    }

    @Test
    void invoiceEstimate_withoutAnyRate_returnsBadRequest() throws Exception {
        workspace.setHourlyRate(null);
        workspaceRepository.save(workspace);
        client.setHourlyRate(null);
        clientRepository.save(client);
        saveEntry(project);

        mockMvc.perform(post(ESTIMATE_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estimateJson(client.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(HOURLY_RATE_NOT_SET));
    }

    @Test
    void reportByClient_excludesEntriesWithoutProject() throws Exception {
        saveEntry(project);
        saveEntry(null);

        mockMvc.perform(post(SUMMARY_URL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(admin))
                        .header(WORKSPACE_HEADER, workspace.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(summaryJson(client.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEntriesCount").value(1));
    }

    private String estimateJson(Long... clientIds) {
        return """
                {"from": "%s", "to": "%s", "tz": "UTC", "includeWithoutProject": true, "clientIds": %s}
                """.formatted(periodStart(), periodEnd(), java.util.Arrays.toString(clientIds));
    }

    private String estimateJsonWithoutClient() {
        return """
                {"from": "%s", "to": "%s", "tz": "UTC", "includeWithoutProject": true}
                """.formatted(periodStart(), periodEnd());
    }

    private String summaryJson(Long clientId) {
        return """
                {"from": "%s", "to": "%s", "tz": "UTC", "includeWithoutProject": true,
                 "clientIds": [%d], "groupBy": ["PROJECT"]}
                """.formatted(periodStart(), periodEnd(), clientId);
    }

    private Instant periodStart() {
        return Instant.now().minus(7, ChronoUnit.DAYS);
    }

    private Instant periodEnd() {
        return Instant.now().plus(1, ChronoUnit.DAYS);
    }

    private void saveEntry(ProjectEntity entryProject) {
        Instant start = Instant.now().minus(1, ChronoUnit.DAYS);
        timeEntryRepository.save(TimeEntryEntity.builder()
                .workspace(workspace)
                .user(admin)
                .project(entryProject)
                .description("Работа")
                .startTime(start)
                .endTime(start.plus(1, ChronoUnit.HOURS))
                .duration(3600L)
                .build());
    }

    private UserEntity saveUser(String email) {
        return userRepository.save(UserEntity.builder()
                .email(email)
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
    }

    private void saveMembership(UserEntity user, WorkspaceRole role) {
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(role)
                .build());
    }

    private String token(UserEntity user) {
        return jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
