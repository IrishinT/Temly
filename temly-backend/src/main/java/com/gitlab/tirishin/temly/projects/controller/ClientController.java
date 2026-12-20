package com.gitlab.tirishin.temly.projects.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.projects.dto.ClientRequest;
import com.gitlab.tirishin.temly.projects.dto.ClientResponse;
import com.gitlab.tirishin.temly.projects.service.ClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Clients", description = "Управление клиентами воркспейса")
@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @Operation(
            summary = "Создать клиента",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping
    public ResponseEntity<@NonNull ClientResponse> createClient(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ClientRequest request
    ) {
        ClientResponse response = clientService.createClient(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Получить список клиентов с проектами",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping
    public ResponseEntity<@NonNull List<ClientResponse>> getAllClients(
            @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        return ResponseEntity.ok(clientService.getAllClients(includeArchived));
    }

    @Operation(
            summary = "Получить клиента по ID",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull ClientResponse> getClientById(@PathVariable Long id) {
        return ResponseEntity.ok(clientService.getClientById(id));
    }

    @Operation(
            summary = "Редактировать клиента",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull ClientResponse> updateClient(
            @PathVariable Long id,
            @Valid @RequestBody ClientRequest request
    ) {
        return ResponseEntity.ok(clientService.updateClient(id, request));
    }

    @Operation(
            summary = "Архивировать / Разархивировать клиента",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PatchMapping("/{id}/archive")
    public ResponseEntity<@NonNull ClientResponse> toggleArchive(@PathVariable Long id) {
        return ResponseEntity.ok(clientService.toggleArchive(id));
    }

    /*
    Удаляет клиента вместе с его проектами,
    возвращает ClientResponse содержащий удаленного клиента и список его проектов
     */
    @Operation(
            summary = "Удалить клиента",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @DeleteMapping("/{id}/delete")
    public ResponseEntity<@NonNull ClientResponse> deleteClient(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(clientService.deleteClient(id, currentUser.getId()));
    }
}
