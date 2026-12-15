package com.gitlab.tirishin.temly.workspace.service;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import com.gitlab.tirishin.temly.user.repo.UserRepository;
import com.gitlab.tirishin.temly.workspace.dto.CreateWorkspaceRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateWorkspaceRequest;
import com.gitlab.tirishin.temly.workspace.dto.UpdateWorkspaceSettingsRequest;
import com.gitlab.tirishin.temly.workspace.dto.UserWorkspaceResponse;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceResponse;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceSettingsResponse;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.CompanyCountry;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceActivityLogService activityLogService;

    /**
     * Создать новое пространство
     */
    @Transactional
    public WorkspaceResponse createWorkspace(Long userId, CreateWorkspaceRequest request) {
        UserEntity owner = userRepository.lockActiveUser(userId);
        limitsService.requireBelow(limits.maxTeamWorkspacesPerUser(),
                () -> workspaceMemberRepository.countByUserIdAndRoleAndWorkspaceIsPersonalFalse(
                        userId, WorkspaceRole.OWNER),
                WORKSPACE_LIMIT_REACHED);

        limitsService.requireBelow(limits.maxTeamWorkspaces(),
                workspaceRepository::countByIsPersonalFalse, TEAM_WORKSPACE_LIMIT_REACHED);

        WorkspaceEntity workspace = WorkspaceEntity.builder()
                .name(request.name().trim())
                .isPersonal(false)
                .build();
        WorkspaceEntity savedWorkspace = workspaceRepository.save(workspace);

        WorkspaceMemberEntity membership = WorkspaceMemberEntity.builder()
                .workspace(savedWorkspace)
                .user(owner)
                .role(WorkspaceRole.OWNER)
                .build();
        workspaceMemberRepository.save(membership);
        activityLogService.record(
                savedWorkspace.getId(),
                userId,
                WorkspaceActivityEventType.MEMBER_ADDED,
                WorkspaceActivitySubjectType.MEMBER,
                userId,
                Map.of("name", owner.getFullName() == null ? "" : owner.getFullName())
        );

        return WorkspaceResponse.fromEntity(savedWorkspace);
    }

    /**
     * Получить список всех пространств текущего пользователя с его ролями в них
     */
    public List<UserWorkspaceResponse> getMyWorkspaces(Long userId) {
        return workspaceMemberRepository.findAllByUserId(userId)
                .stream()
                .map(UserWorkspaceResponse::fromMemberEntity)
                .toList();
    }

    /**
     * Получить информацию о конкретном пространстве
     */
    public WorkspaceResponse getWorkspaceById(Long userId, Long workspaceId) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);
        return WorkspaceResponse.fromEntity(member.getWorkspace());
    }

    /**
     * Переименовать пространство
     */
    @Transactional
    public WorkspaceResponse updateWorkspace(Long userId, Long workspaceId, UpdateWorkspaceRequest request) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);

        if (!member.getRole().hasPermission(WorkspacePermission.WORKSPACE_UPDATE)) {
            throw new AccessDeniedException(ACCESS_DENIED, "No permission to update workspace");
        }

        WorkspaceEntity workspace = member.getWorkspace();

        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_EDIT_FORBIDDEN,
                    "Cannot rename personal workspace id=" + workspaceId
            );
        }

        String oldName = workspace.getName();
        String newName = request.name().trim();
        workspace.setName(newName);
        WorkspaceEntity updated = workspaceRepository.save(workspace);
        if (!Objects.equals(oldName, newName)) {
            activityLogService.record(
                    workspaceId,
                    userId,
                    WorkspaceActivityEventType.WORKSPACE_SETTINGS_CHANGED,
                    null,
                    null,
                    Map.of("changedKeys", List.of("workspaceName"))
            );
        }

        return WorkspaceResponse.fromEntity(updated);
    }

    /**
     * Получить настройки пространства (реквизиты и валюта)
     */
    public WorkspaceSettingsResponse getSettings(Long userId, Long workspaceId) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);
        // Роль берём из участника: у эндпоинтов /workspaces контекст X-Workspace-Id не заполняется
        return WorkspaceSettingsResponse.fromEntity(
                member.getWorkspace(),
                member.getRole().hasPermission(WorkspacePermission.RATES_VIEW)
        );
    }

    /**
     * Заменить настройки пространства (для OWNER и ADMIN, включая личное пространство)
     */
    @Transactional
    public WorkspaceSettingsResponse updateSettings(Long userId, Long workspaceId,
                                                    UpdateWorkspaceSettingsRequest request) {
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);

        if (!member.getRole().hasPermission(WorkspacePermission.WORKSPACE_UPDATE)) {
            throw new AccessDeniedException(ACCESS_DENIED, "No permission to update workspace settings");
        }

        WorkspaceEntity workspace = member.getWorkspace();

        // В личном пространстве доступны валюта и ставка: без ИНН, названия, адреса, блокировок и часового пояса
        if (workspace.isPersonal()
                && (blankToNull(request.companyName()) != null
                || blankToNull(request.companyAddress()) != null
                || Boolean.TRUE.equals(request.preventProjectDelete())
                || request.editLockDays() != null
                || blankToNull(request.timeZone()) != null
                || blankToNull(request.companyTaxId()) != null)) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN,
                    "Personal workspace id=" + workspaceId + " allows only tax ID and currency settings"
            );
        }

        // Страна по умолчанию RU. Налоговый номер проверяется по правилу выбранной страны
        CompanyCountry country = request.companyCountry() == null
                ? CompanyCountry.RU
                : CompanyCountry.fromCode(request.companyCountry()).orElseThrow(() -> new BadRequestException(
                        COMPANY_COUNTRY_UNSUPPORTED,
                        "Unsupported company country: " + request.companyCountry()
                ));

        String taxId = blankToNull(request.companyTaxId());
        if (taxId != null && !country.isValidTaxId(taxId)) {
            throw new BadRequestException(
                    TAX_ID_INVALID,
                    "Tax ID does not match the format of country " + country.name()
            );
        }

        String companyName = blankToNull(request.companyName());
        String companyAddress = blankToNull(request.companyAddress());
        boolean preventProjectDelete = Boolean.TRUE.equals(request.preventProjectDelete());
        // Не переданный флаг означает значение по умолчанию (true). В личном пространстве флаг всегда false
        boolean preventClientDelete = !workspace.isPersonal()
                && (request.preventClientDelete() == null || request.preventClientDelete());

        // Часовой пояс пространства: null означает, что для отчётов используется пояс из запроса
        String timeZone = blankToNull(request.timeZone());
        if (timeZone != null && !ZoneId.getAvailableZoneIds().contains(timeZone)) {
            throw new BadRequestException(TIME_ZONE_INVALID, "Unknown time zone: " + timeZone);
        }

        List<String> changedKeys = new ArrayList<>();
        addChanged(changedKeys, "companyName", workspace.getCompanyName(), companyName);
        addChanged(changedKeys, "companyCountry", workspace.getCompanyCountry(), country.name());
        addChanged(changedKeys, "companyTaxId", workspace.getCompanyTaxId(), taxId);
        addChanged(changedKeys, "companyAddress", workspace.getCompanyAddress(), companyAddress);
        addChanged(changedKeys, "currencyCode", workspace.getCurrencyCode(), request.currencyCode());
        addChanged(changedKeys, "preventProjectDelete", workspace.isPreventProjectDelete(), preventProjectDelete);
        addChanged(changedKeys, "preventClientDelete", workspace.isPreventClientDelete(), preventClientDelete);
        addChanged(changedKeys, "editLockDays", workspace.getEditLockDays(), request.editLockDays());
        addChanged(changedKeys, "timeZone", workspace.getTimeZone(), timeZone);
        addChanged(changedKeys, "hourlyRate", workspace.getHourlyRate(), request.hourlyRate());

        Map<String, Object> activityDetails = new HashMap<>();
        activityDetails.put("changedKeys", changedKeys);
        if (changedKeys.contains("currencyCode")) {
            activityDetails.put("currencyCode", valueChange(workspace.getCurrencyCode(), request.currencyCode()));
        }
        if (changedKeys.contains("hourlyRate")) {
            activityDetails.put("hourlyRate", valueChange(workspace.getHourlyRate(), request.hourlyRate()));
        }

        workspace.setCompanyName(companyName);
        workspace.setCompanyCountry(country.name());
        workspace.setCompanyTaxId(taxId);
        workspace.setCompanyAddress(companyAddress);
        workspace.setCurrencyCode(request.currencyCode());
        workspace.setPreventProjectDelete(preventProjectDelete);
        workspace.setPreventClientDelete(preventClientDelete);
        workspace.setEditLockDays(request.editLockDays());
        workspace.setTimeZone(timeZone);

        // Ставка пространства: право RATES_MANAGE есть у ADMIN и OWNER, как и WORKSPACE_UPDATE выше
        workspace.setHourlyRate(request.hourlyRate());

        WorkspaceEntity savedWorkspace = workspaceRepository.save(workspace);
        if (!changedKeys.isEmpty()) {
            activityLogService.record(
                    workspaceId,
                    userId,
                    WorkspaceActivityEventType.WORKSPACE_SETTINGS_CHANGED,
                    null,
                    null,
                    activityDetails
            );
        }

        return WorkspaceSettingsResponse.fromEntity(
                savedWorkspace,
                member.getRole().hasPermission(WorkspacePermission.RATES_VIEW)
        );
    }

    /**
     * Удалить пространство
     */
    @Transactional
    public void deleteWorkspace(Long userId, Long workspaceId) {
        userRepository.lockActiveUser(userId);
        WorkspaceMemberEntity member = findMemberOrThrow(workspaceId, userId);

        if (!member.getRole().hasPermission(WorkspacePermission.WORKSPACE_DELETE)) {
            throw new AccessDeniedException(ACCESS_DENIED, "Only OWNER can delete workspace");
        }

        WorkspaceEntity workspace = member.getWorkspace();

        if (workspace.isPersonal()) {
            throw new BadRequestException(
                    WORKSPACE_PERSONAL_DELETE_FORBIDDEN,
                    "Cannot delete personal workspace id=" + workspaceId
            );
        }

        workspaceRepository.delete(workspace);
    }

    /**
     * Нормализация необязательной строки: пробелы по краям убираются, пустая строка превращается в null
     */
    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void addChanged(List<String> changedKeys, String key, Object oldValue, Object newValue) {
        boolean changed = oldValue instanceof java.math.BigDecimal oldRate
                && newValue instanceof java.math.BigDecimal newRate
                ? oldRate.compareTo(newRate) != 0
                : !Objects.equals(oldValue, newValue);
        if (changed) {
            changedKeys.add(key);
        }
    }

    private static Map<String, Object> valueChange(Object oldValue, Object newValue) {
        Map<String, Object> change = new HashMap<>();
        change.put("from", oldValue);
        change.put("to", newValue);
        return change;
    }

    private WorkspaceMemberEntity findMemberOrThrow(Long workspaceId, Long userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        WORKSPACE_NOT_FOUND,
                        String.format("Workspace id=%d not found or user id=%d is not a member", workspaceId, userId)
                ));
    }
}
