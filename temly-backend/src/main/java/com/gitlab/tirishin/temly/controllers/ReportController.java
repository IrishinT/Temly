package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.reports.ReportSummaryRequest;
import com.gitlab.tirishin.temly.models.reports.ReportSummaryResponse;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reports", description = "Модуль динамических отчетов и настраиваемых сводок")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(
            summary = "Построить динамический сводный отчет",
            description = "Строит рекурсивное дерево отчета на основе переданной цепочки измерений groupBy." +
                    "Поддерживает фильтрацию по проектам, пользователям, тексту задач и учету задач без проекта. ",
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
            @ApiResponse(responseCode = "200", description = "Отчет успешно сгенерирован"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации (некорректные даты или пустая цепочка groupBy)"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Отсутствует доступ к рабочему пространству")
    })
    @PostMapping("/summary")
    public ResponseEntity<@NonNull ReportSummaryResponse> getSummaryReport(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ReportSummaryRequest request
    ) {
        ReportSummaryResponse response = reportService.generateSummaryReport(
                currentUser.getId(),
                request
        );
        return ResponseEntity.ok(response);
    }
}