package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.dashboard.DashboardOverviewResponse;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Tag(name = "Dashboard", description = "Аналитический дашборд")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(
            summary = "Получить сводные графики и метрики для дашборда",
            description = "Возвращает пакет данных для визуализации (KPI, таймлайн, тепловую карту, тренды и т.д.). " +
                    "Обычный пользователь (MEMBER) видит данные только по себе.",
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
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Данные аналитики успешно получены"),
            @ApiResponse(responseCode = "400", description = "Некорректный диапазон дат или формат параметров"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Отсутствует доступ к рабочему пространству")
    })
    @GetMapping
    public ResponseEntity<@NonNull DashboardOverviewResponse> getDashboard(
            @AuthenticationPrincipal SecurityUser currentUser,

            @Parameter(description = "Начало периода (ISO-8601)", example = "2026-08-01T00:00:00Z", required = true)
            @RequestParam Instant from,

            @Parameter(description = "Конец периода (не включая) (ISO-8601)", example = "2026-09-01T00:00:00Z", required = true)
            @RequestParam Instant to,

            @Parameter(description = "Часовой пояс клиента (fallback: UTC)", example = "Europe/Moscow")
            @RequestParam(required = false, defaultValue = "UTC") String tz,

            @Parameter(description = "Фильтр по конкретному пользователю (игнорируется для MEMBER)")
            @RequestParam(required = false) Long userId,

            @Parameter(description = "Фильтр по конкретному проекту")
            @RequestParam(required = false) Long projectId
    ) {
        DashboardOverviewResponse response = dashboardService.getDashboard(
                currentUser.getId(),
                from,
                to,
                tz,
                userId,
                projectId
        );
        return ResponseEntity.ok(response);
    }
}