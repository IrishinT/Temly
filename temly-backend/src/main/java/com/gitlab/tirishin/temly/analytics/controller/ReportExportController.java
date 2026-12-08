package com.gitlab.tirishin.temly.analytics.controller;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.service.ReportExportService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Exports", description = "Модуль выгрузки отчётов в xlxs")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportExportController {

    private static final String EXCEL_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportExportService reportExportService;

    @Operation(
            summary = "Экспортировать отчет в файл Excel (.xlsx)",
            description = "Генерирует плоскую таблицу Excel со всеми отфильтрованными записями времени для удобной аналитики и сводных таблиц.",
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
            @ApiResponse(
                    responseCode = "200",
                    description = "Файл Excel успешно сгенерирован",
                    content = @Content(mediaType = EXCEL_CONTENT_TYPE, schema = @Schema(type = "string", format = "binary"))
            ),
            @ApiResponse(responseCode = "400", description = "Ошибка параметров фильтрации или невалидные даты"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Отсутствует доступ к рабочему пространству")
    })
    @PostMapping("/export/excel")
    public ResponseEntity<byte[]> exportSummaryReportToExcel(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ReportExportRequest request
    ) {
        byte[] excelBytes = reportExportService.exportToExcel(currentUser.getId(), request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"time-entries-report.xlsx\"")
                .contentType(MediaType.parseMediaType(EXCEL_CONTENT_TYPE))
                .body(excelBytes);
    }

}
