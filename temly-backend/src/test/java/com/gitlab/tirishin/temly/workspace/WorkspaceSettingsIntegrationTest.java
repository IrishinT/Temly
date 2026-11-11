package com.gitlab.tirishin.temly.workspace;

import com.gitlab.tirishin.temly.security.JwtService;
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
import org.springframework.test.web.servlet.MockMvc;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.COMPANY_COUNTRY_UNSUPPORTED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TAX_ID_INVALID;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.TIME_ZONE_INVALID;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class WorkspaceSettingsIntegrationTest {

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

    private Long workspaceId;
    private Long personalWorkspaceId;
    private String ownerToken;
    private String memberToken;

    @BeforeEach
    void setUp() {
        TestDatabase.truncateAll(jdbc);

        WorkspaceEntity workspace = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Команда")
                .isPersonal(false)
                .build());
        workspaceId = workspace.getId();

        WorkspaceEntity personal = workspaceRepository.save(WorkspaceEntity.builder()
                .name("Personal")
                .isPersonal(true)
                .build());
        personalWorkspaceId = personal.getId();

        UserEntity owner = saveUser("owner@company.ru");
        UserEntity member = saveUser("member@company.ru");
        saveMembership(workspace, owner, WorkspaceRole.OWNER);
        saveMembership(workspace, member, WorkspaceRole.MEMBER);
        saveMembership(personal, owner, WorkspaceRole.OWNER);

        ownerToken = tokenFor(owner);
        memberToken = tokenFor(member);
    }

    @Test
    void updateSettings_personalWorkspace_withCompanyName_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", personalWorkspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyName": "ИП Иванов", "currencyCode": "RUB"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN));
    }

    @Test
    void updateSettings_personalWorkspace_withTaxId_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", personalWorkspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyCountry": "DE", "companyTaxId": "DE123456789", "currencyCode": "EUR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN));
    }

    @Test
    void updateSettings_personalWorkspace_withCurrencyAndHourlyRate_saves() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", personalWorkspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyCountry": "DE", "currencyCode": "EUR", "hourlyRate": 2000.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencyCode").value("EUR"))
                .andExpect(jsonPath("$.hourlyRate").value(2000.0));
    }

    @Test
    void getSettings_newWorkspace_returnsDefaultCurrencyAndEmptyRequisites() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencyCode").value("RUB"))
                .andExpect(jsonPath("$.companyCountry").value("RU"))
                .andExpect(jsonPath("$.preventClientDelete").value(true))
                .andExpect(jsonPath("$.companyName").doesNotExist())
                .andExpect(jsonPath("$.companyTaxId").doesNotExist());
    }

    @Test
    void updateSettings_byOwner_trimsValuesAndTurnsBlankIntoNull() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyName": "  ООО Ромашка  ", "companyTaxId": "7701234567",
                                 "companyAddress": "   ", "currencyCode": "USD"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("ООО Ромашка"))
                .andExpect(jsonPath("$.companyTaxId").value("7701234567"))
                .andExpect(jsonPath("$.companyAddress").doesNotExist())
                .andExpect(jsonPath("$.currencyCode").value("USD"));

        mockMvc.perform(get("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencyCode").value("USD"));
    }

    @Test
    void updateSettings_byMember_isForbidden() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyName": "Чужая компания", "currencyCode": "EUR"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateSettings_invalidCurrencyCode_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "rub"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateSettings_taxIdDoesNotMatchCountry_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyCountry": "RU", "companyTaxId": "12345", "currencyCode": "RUB"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(TAX_ID_INVALID));
    }

    @Test
    void updateSettings_unsupportedCountry_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyCountry": "XX", "currencyCode": "RUB"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(COMPANY_COUNTRY_UNSUPPORTED));
    }

    @Test
    void updateSettings_preventClientDelete_isStoredAndReturned() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "RUB", "preventProjectDelete": true, "preventClientDelete": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preventProjectDelete").value(true))
                .andExpect(jsonPath("$.preventClientDelete").value(true));
    }

    @Test
    void updateSettings_personalWorkspace_clientDeleteLockIsAlwaysOff() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", personalWorkspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "RUB", "preventClientDelete": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preventClientDelete").value(false));
    }

    @Test
    void updateSettings_timeZone_isStoredAndReturned() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "RUB", "timeZone": "Asia/Yekaterinburg"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("Asia/Yekaterinburg"));
    }

    @Test
    void updateSettings_unknownTimeZone_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", workspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "RUB", "timeZone": "Mars/Olympus"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(TIME_ZONE_INVALID));
    }

    @Test
    void updateSettings_personalWorkspace_withTimeZone_returnsBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/workspaces/{id}/settings", personalWorkspaceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currencyCode": "RUB", "timeZone": "Europe/Berlin"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN));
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

    private void saveMembership(WorkspaceEntity workspace, UserEntity user, WorkspaceRole role) {
        workspaceMemberRepository.save(WorkspaceMemberEntity.builder()
                .workspace(workspace)
                .user(user)
                .role(role)
                .build());
    }

    private String tokenFor(UserEntity user) {
        return jwtService.generateToken(user.getId(), user.getEmail(), user.getTokenVersion());
    }
}
