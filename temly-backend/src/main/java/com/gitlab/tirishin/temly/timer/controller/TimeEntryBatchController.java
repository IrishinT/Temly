package com.gitlab.tirishin.temly.timer.controller;

import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchDeleteEntriesRequest;
import com.gitlab.tirishin.temly.timer.dto.batch.BatchUpdateEntriesRequest;
import com.gitlab.tirishin.temly.timer.service.TimeEntryBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Пакетные операции над записями времени
 */
@RestController
@RequestMapping("/api/v1/timer")
@RequiredArgsConstructor
public class TimeEntryBatchController {

    private final TimeEntryBatchService timeEntryBatchService;

    @Operation(
            summary = "Пакетное удаление записей времени",
            description = "Удаляет переданные записи. Без права TIME_ENTRIES_MANAGE_ALL — только записи текущего пользователя; " +
                    "OWNER и ADMIN могут удалять записи любых участников.",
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
        timeEntryBatchService.batchDelete(currentUser.getId(), request.ids());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Пакетное обновление записей времени",
            description = "Массово обновляет описание, проект или теги у выбранных записей. Поля, не переданные в запросе, остаются без изменений. " +
                    "OWNER и ADMIN могут обновлять записи любых участников; запущенный чужой таймер не меняется.",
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
        List<TimeEntryResponse> response = timeEntryBatchService.batchUpdate(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }
}
