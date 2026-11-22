package com.gitlab.tirishin.temly.timer.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.timer.dto.StartTimerRequest;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.service.TimerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Таймер пользователя: запуск, остановка и текущая запись
 */
@RestController
@RequestMapping("/api/v1/timer")
@RequiredArgsConstructor
public class TimerController {

    private final TimerService timerService;

    @Operation(
            summary = "Запустить таймер в текущем пространстве",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping("/start")
    public ResponseEntity<@NonNull TimeEntryResponse> startTimer(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody StartTimerRequest request
    ) {
        TimeEntryResponse response = timerService.startTimer(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Остановить активный таймер",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping("/stop")
    public ResponseEntity<@NonNull TimeEntryResponse> stopTimer(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        TimeEntryResponse response = timerService.stopTimer(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Получить активный таймер пользователя",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1234",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping("/get")
    public ResponseEntity<@NonNull TimeEntryResponse> getCurrentTimer(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        return timerService.getCurrentTimer(currentUser.getId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
