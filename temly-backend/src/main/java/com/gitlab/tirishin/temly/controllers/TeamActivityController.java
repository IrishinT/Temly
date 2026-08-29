package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.teamactivity.TeamActivityResponse;
import com.gitlab.tirishin.temly.services.TeamActivityService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Team Activity", description = "Мониторинг активности команды в реальном времени")
@RestController
@RequestMapping("/api/v1/team-activity")
@RequiredArgsConstructor
public class TeamActivityController {

    private final TeamActivityService teamActivityService;

    @Operation(
            summary = "Получить сводку активности команды за сегодня",
            description = "Возвращает текущие статусы сотрудников (активные и завершенные таймеры), " +
                    "почасовой пульс команды (0..23 ч) и доли проектов за сегодня с учетом часового пояса клиента.",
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
            @ApiResponse(responseCode = "200", description = "Данные активности успешно получены"),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры запроса или отсутствует заголовок X-Workspace-Id"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Доступ запрещен")
    })
    @GetMapping
    public ResponseEntity<@NonNull TeamActivityResponse> getTeamActivity(
            @Parameter(description = "Часовой пояс клиента (например, Europe/Moscow, UTC)", example = "Europe/Moscow")
            @RequestParam(required = false, defaultValue = "UTC") String tz,

            @Parameter(description = "Фильтр по конкретному пользователю (ID)")
            @RequestParam(required = false) Long userId,

            @Parameter(description = "Фильтр по конкретному проекту (ID)")
            @RequestParam(required = false) Long projectId
    ) {
        TeamActivityResponse response = teamActivityService.getTeamActivity(
                tz,
                userId,
                projectId
        );
        return ResponseEntity.ok(response);
    }
}