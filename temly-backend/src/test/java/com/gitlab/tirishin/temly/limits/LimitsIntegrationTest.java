package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.security.JwtService;
import com.gitlab.tirishin.temly.security.WorkspaceContextFilter;
import com.gitlab.tirishin.temly.support.IntegrationTest;
import com.gitlab.tirishin.temly.support.TestDatabase;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@TestPropertySource(properties = {
        "application.limits.max-clients-per-workspace=2",
        "application.limits.max-batch-size=2",
        "application.limits.max-users=1",
        "application.limits.registration-allowed-domains= Company.RU , @partner.com"
})
class LimitsIntegrationTest {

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

    private String token;
    private Long workspaceId;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        UserEntity user = userRepository.save(UserEntity.builder()
                .email("owner@company.ru")
                .passwordHash("hash")
                .firstName("Иван")
                .lastName("Петров")
                .isVerified(true)
                .build());
        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build());
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(WorkspaceRole.OWNER)
                .build());

        workspaceId = workspace.getId();
        token = jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }

    @Test
    void clientsLimit_allowsUpToLimitAndRejectsNextOne() throws Exception {
        createClient("First").andExpect(status().isCreated());
        createClient("Second").andExpect(status().isCreated());

        createClient("Third")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(CLIENTS_LIMIT_REACHED));
    }

    @Test
    void batchSize_rejectsSelectionAboveLimit() throws Exception {
        mockMvc.perform(post("/api/v1/timer/batch-delete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1,2,3]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(BATCH_TOO_LARGE));
    }

    @Test
    void reportRange_rejectsPeriodLongerThanDefaultLimit() throws Exception {
        // Лимит по умолчанию 366 дней, период на день длиннее
        mockMvc.perform(get("/api/v1/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                        .param("from", "2026-01-01T00:00:00Z")
                        .param("to", "2027-01-03T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(REPORT_RANGE_TOO_LARGE));
    }

    @Test
    void registration_rejectsEmailDomainOutsideAllowedList() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Иван","lastName":"Петров","email":"user@other.org","password":"password1"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(REGISTRATION_DOMAIN_NOT_ALLOWED));
    }

    @Test
    void userLimit_rejectsRegistrationWhenInstanceIsFull() throws Exception {
        // В setUp уже есть один пользователь, а лимит 1: домен разрешён, поэтому отказ именно по лимиту
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Пётр","lastName":"Сидоров","email":"new@company.ru","password":"password1"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(USER_LIMIT_REACHED));
    }

    @Test
    void config_exposesNormalizedAllowedDomainsWithoutAuthorization() throws Exception {
        mockMvc.perform(get("/api/v1/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationEnabled").value(true))
                .andExpect(jsonPath("$.registrationAllowedDomains[0]").value("company.ru"))
                .andExpect(jsonPath("$.registrationAllowedDomains[1]").value("partner.com"))
                .andExpect(jsonPath("$.registrationAllowedDomains.length()").value(2));
    }

    private ResultActions createClient(String name) throws Exception {
        String body = """
                {"name":"%s","color":"%s"}
                """.formatted(name, PaletteColor.values()[0].name());
        return mockMvc.perform(post("/api/v1/clients")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(WorkspaceContextFilter.WORKSPACE_HEADER, workspaceId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
