package com.gitlab.tirishin.temly.projects.service;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.DuplicateResourceException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.projects.dto.ClientRequest;
import com.gitlab.tirishin.temly.projects.dto.ClientResponse;
import com.gitlab.tirishin.temly.projects.dto.ProjectResponse;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ClientRepository;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.security.WorkspaceContextHolder;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceEntity;
import com.gitlab.tirishin.temly.workspace.dto.WorkspaceActivityLogEvent;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivityEventType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceActivitySubjectType;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceRepository;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceActivityLogService;
import com.gitlab.tirishin.temly.workspace.service.WorkspaceLockPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.ACCESS_DENIED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.CLIENTS_LIMIT_REACHED;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.CLIENT_NAME_TAKEN;
import static com.gitlab.tirishin.temly.common.exception.ErrorCode.CLIENT_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository clientRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceLockPolicy workspaceLockPolicy;
    private final ProjectRepository projectRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;
    private final WorkspaceActivityLogService activityLogService;

    @Transactional
    public ClientResponse createClient(Long actorUserId, ClientRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.CLIENTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();

        limitsService.requireBelow(limits.maxClientsPerWorkspace(),
                () -> clientRepository.countByWorkspaceId(workspaceId), CLIENTS_LIMIT_REACHED);

        String normalizedName = request.name().trim();

        if (clientRepository.existsByWorkspaceIdAndName(workspaceId, normalizedName)) {
            throw new DuplicateResourceException(CLIENT_NAME_TAKEN, "Client name already exists: " + normalizedName);
        }

        requireRateManageIfChanged(null, request.hourlyRate());

        WorkspaceEntity workspaceProxy = workspaceRepository.getReferenceById(workspaceId);

        ClientEntity client = ClientEntity.builder()
                .workspace(workspaceProxy)
                .name(normalizedName)
                .color(request.color())
                .notes(request.notes())
                .hourlyRate(request.hourlyRate())
                .isArchived(false)
                .build();

        ClientEntity saved = clientRepository.save(client);
        activityLogService.record(
                workspaceId, actorUserId, WorkspaceActivityEventType.CLIENT_CREATED,
                WorkspaceActivitySubjectType.CLIENT, saved.getId(), Map.of("name", saved.getName())
        );

        return ClientResponse.of(saved, Collections.emptyList(), WorkspaceContextHolder.hasPermission(WorkspacePermission.RATES_VIEW));
    }

    public List<ClientResponse> getAllClients(boolean includeArchived) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        boolean canViewRate = WorkspaceContextHolder.hasPermission(WorkspacePermission.RATES_VIEW);

        List<ClientEntity> clients = includeArchived
                ? clientRepository.findAllByWorkspaceIdOrderByNameAsc(workspaceId)
                : clientRepository.findAllActiveByWorkspaceIdOrderByNameAsc(workspaceId);

        List<ProjectEntity> projects = includeArchived
                ? projectRepository.findAllByWorkspaceId(workspaceId)
                : projectRepository.findAllActiveByWorkspaceId(workspaceId);

        Map<Long, List<ProjectResponse>> projectsByClientId = projects.stream()
                .filter(p -> p.getClient() != null)
                .collect(Collectors.groupingBy(
                        p -> p.getClient().getId(),
                        Collectors.mapping(ProjectResponse::fromEntity, Collectors.toList())
                ));

        return clients.stream()
                .map(client -> ClientResponse.of(
                        client,
                        projectsByClientId.getOrDefault(client.getId(), Collections.emptyList()),
                        canViewRate
                ))
                .toList();
    }

    public ClientResponse getClientById(Long id) {
        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ClientEntity client = findClientOrThrow(workspaceId, id);

        List<ProjectResponse> projects = projectRepository.findAllByWorkspaceId(workspaceId).stream()
                .filter(p -> p.getClient().getId().equals(id))
                .map(ProjectResponse::fromEntity)
                .toList();

        return ClientResponse.of(client, projects, WorkspaceContextHolder.hasPermission(WorkspacePermission.RATES_VIEW));
    }

    @Transactional
    public ClientResponse updateClient(Long id, ClientRequest request) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.CLIENTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ClientEntity client = findClientOrThrow(workspaceId, id);
        String newName = request.name().trim();

        if (!client.getName().equalsIgnoreCase(newName) &&
                clientRepository.existsByWorkspaceIdAndName(workspaceId, newName)) {
            throw new DuplicateResourceException(CLIENT_NAME_TAKEN, "Client name already exists: " + newName);
        }

        requireRateManageIfChanged(client.getHourlyRate(), request.hourlyRate());

        client.setName(newName);
        client.setColor(request.color());
        client.setNotes(request.notes());
        client.setHourlyRate(request.hourlyRate());

        ClientEntity updated = clientRepository.save(client);
        return getClientById(updated.getId());
    }

    @Transactional
    public ClientResponse toggleArchive(Long id) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.CLIENTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ClientEntity client = findClientOrThrow(workspaceId, id);

        client.setArchived(!client.isArchived());
        ClientEntity updated = clientRepository.save(client);
        return getClientById(updated.getId());
    }

    /**
     * Ставку клиента меняет только роль с правом RATES_MANAGE. Совпадающая ставка не считается изменением,
     * поэтому MANAGER может сохранить клиента, не трогая ставку
     */
    private void requireRateManageIfChanged(BigDecimal currentRate, BigDecimal newRate) {
        boolean changed = currentRate == null
                ? newRate != null
                : newRate == null || currentRate.compareTo(newRate) != 0;
        if (changed && !WorkspaceContextHolder.hasPermission(WorkspacePermission.RATES_MANAGE)) {
            throw new AccessDeniedException(ACCESS_DENIED, "No permission to change client hourly rate");
        }
    }

    public ClientEntity findClientOrThrow(Long workspaceId, Long id) {
        return clientRepository.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(CLIENT_NOT_FOUND,
                        String.format("Client id=%d not found in workspace id=%d", id, workspaceId)));
    }

    @Transactional
    public ClientResponse deleteClient(Long id, Long actorUserId) {
        WorkspaceContextHolder.requirePermission(WorkspacePermission.CLIENTS_MANAGE);

        Long workspaceId = WorkspaceContextHolder.getRequiredWorkspaceId();
        ClientEntity client = findClientOrThrow(workspaceId, id);

        ensureClientDeletionAllowed(workspaceId, id);
        requireClientArchived(client);

        List<ProjectEntity> clientProjects = deleteAndGetAllProjectsByClientId(id);
        List<WorkspaceActivityLogEvent> activityEvents = clientProjects.stream()
                .map(project -> new WorkspaceActivityLogEvent(
                        workspaceId,
                        actorUserId,
                        WorkspaceActivityEventType.PROJECT_DELETED,
                        WorkspaceActivitySubjectType.PROJECT,
                        project.getId(),
                        Map.of("name", project.getName())
                ))
                .collect(Collectors.toCollection(java.util.ArrayList::new));
        activityEvents.add(new WorkspaceActivityLogEvent(
                workspaceId,
                actorUserId,
                WorkspaceActivityEventType.CLIENT_DELETED,
                WorkspaceActivitySubjectType.CLIENT,
                client.getId(),
                Map.of("name", client.getName())
        ));
        activityLogService.recordBatch(activityEvents);

        return ClientResponse.of(
                client,
                clientProjects.stream()
                        .map(ProjectResponse::fromEntity)
                        .toList(),
                WorkspaceContextHolder.hasPermission(WorkspacePermission.RATES_VIEW)
        );
    }

    /**
     * Удалять можно только архивного клиента: сначала его нужно заархивировать
     */
    private void requireClientArchived(ClientEntity client) {
        if (!client.isArchived()) {
            throw new BadRequestException(ErrorCode.CLIENT_NOT_ARCHIVED);
        }
    }

    private List<ProjectEntity> deleteAndGetAllProjectsByClientId(
            Long clientId
    ) {
        List<ProjectEntity> clientProjects = projectRepository.findAllByClient_Id(clientId);
        clientRepository.deleteById(clientId);
        return clientProjects;
    }
    private void ensureClientDeletionAllowed(
            Long workspaceId,
            Long clientId
    ) {
        if (projectRepository.existsByClient_Id(clientId)) {
            workspaceLockPolicy.requireProjectDeletionAllowed(workspaceId);
        }
        workspaceLockPolicy.requireClientDeletionAllowed(workspaceId);
    }
}
