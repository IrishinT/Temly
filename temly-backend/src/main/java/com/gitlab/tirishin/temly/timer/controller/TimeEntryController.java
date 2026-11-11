package com.gitlab.tirishin.temly.timer.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.timer.dto.CreateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.StartTimerRequest;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.dto.UpdateTimeEntryRequest;
import com.gitlab.tirishin.temly.timer.dto.WeekSummaryResponse;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchDeleteEntriesRequest;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchUpdateEntriesRequest;
import com.gitlab.tirishin.temly.timer.service.TimeEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/timer")
@RequiredArgsConstructor
public class TimeEntryController {

    private final TimeEntryService timeEntryService;

    /**
     * Запустить таймер в текущем пространстве
     */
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
        TimeEntryResponse response = timeEntryService.startTimer(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Остановить активный таймер
     */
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
        TimeEntryResponse response = timeEntryService.stopTimer(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    /**
     * Получить активный таймер пользователя
     */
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
        return timeEntryService.getCurrentTimer(currentUser.getId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Создать запись времени вручную в текущем пространстве
     */
    @Operation(
            summary = "Создать запись времени вручную в текущем пространстве",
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
    @PostMapping("/create")
    public ResponseEntity<@NonNull TimeEntryResponse> createEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody CreateTimeEntryRequest request
    ) {
        TimeEntryResponse response = timeEntryService.createManualEntry(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить историю записей текущего пользователя в текущем пространстве
     */
    @Operation(
            summary = "Получить историю записей текущего пользователя в текущем пространстве",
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
    @GetMapping
    public ResponseEntity<@NonNull Page<@NonNull TimeEntryResponse>> getAllEntries(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<@NonNull TimeEntryResponse> response = timeEntryService.getAllEntries(currentUser.getId(), pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить запись времени по ее ID
     */
    @Operation(
            summary = "Получить запись времени по ее ID",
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
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull TimeEntryResponse> getEntryById(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        TimeEntryResponse response = timeEntryService.getEntryById(currentUser.getId(), id);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить записи за интервал дат для текущего пользователя в текущем пространстве
     */
    @Operation(
            summary = "Получить записи за интервал дат для текущего пользователя в текущем пространстве",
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
    @GetMapping("/period")
    public ResponseEntity<@NonNull List<TimeEntryResponse>> getEntriesForPeriod(
            @AuthenticationPrincipal SecurityUser currentUser,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        List<TimeEntryResponse> response = timeEntryService.getEntriesForPeriod(currentUser.getId(), from, to);
        return ResponseEntity.ok(response);
    }

    /**
     * Редактировать запись времени
     */
    @Operation(
            summary = "Редактировать запись времени",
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
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull TimeEntryResponse> updateEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTimeEntryRequest request
    ) {
        TimeEntryResponse response = timeEntryService.updateEntry(currentUser.getId(), id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Удалить запись времени
     */
    @Operation(
            summary = "Удалить запись времени",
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
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        timeEntryService.deleteEntry(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Получить сводку трекера за неделю со сгруппированными задачами
     */
    @Operation(
            summary = "Получить сводку трекера за неделю",
            description = "Возвращает дни недели от воскресенья к понедельнику со сгруппированными задачами (по описанию, проекту и тегам).",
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
    @GetMapping("/week")
    public ResponseEntity<@NonNull WeekSummaryResponse> getWeekSummary(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Parameter(description = "Любая дата недели (ISO-8601: YYYY-MM-DD). Если не указана — берется сегодня", example = "2026-09-01")
            @RequestParam(required = false) LocalDate date,
            @Parameter(description = "Часовой пояс клиента (по умолчанию UTC)", example = "Europe/Moscow")
            @RequestParam(required = false, defaultValue = "UTC") String tz
    ) {
        WeekSummaryResponse response = timeEntryService.getWeekSummary(currentUser.getId(), date, tz);
        return ResponseEntity.ok(response);
    }

    /**
     * Пакетное удаление записей времени
     */
    @Operation(
            summary = "Пакетное удаление записей времени",
            description = "Удаляет все переданные записи, принадлежащие текущему пользователю в рабочем пространстве.",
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
    @PostMapping("/batch-delete")
    public ResponseEntity<@NonNull Void> batchDelete(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody BatchDeleteEntriesRequest request
    ) {
        timeEntryService.batchDelete(currentUser.getId(), request.ids());
        return ResponseEntity.noContent().build();
    }

    /**
     * Пакетное обновление записей времени
     */
    @Operation(
            summary = "Пакетное обновление записей времени",
            description = "Массово обновляет описание, проект или теги у выбранных записей. Поля, не переданные в запросе, остаются без изменений.",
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
    @PatchMapping("/batch-update")
    public ResponseEntity<@NonNull List<TimeEntryResponse>> batchUpdate(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody BatchUpdateEntriesRequest request
    ) {
        List<TimeEntryResponse> response = timeEntryService.batchUpdate(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }

}
