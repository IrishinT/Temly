package com.gitlab.tirishin.temly.analytics.controller;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportHistoryItem;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.StoredReportExport;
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
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
            @ApiResponse(responseCode = "403", description = "Отсутствует доступ к рабочему пространству"),
            @ApiResponse(responseCode = "503", description = "Сервис временно недоступен")
    })
    @PostMapping("/export/excel")
    public ResponseEntity<Resource> exportSummaryReportToExcel(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ReportExportRequest request
    ) {
        return exportResponse(reportExportService.exportToExcel(currentUser.getId(), request));
    }

    @Operation(summary = "Получить историю выгрузок рабочего пространства")
    @GetMapping("/exports")
    public List<ReportExportHistoryItem> listExports() {
        return reportExportService.listExports();
    }

    @Operation(summary = "Скачать сохранённую выгрузку Excel")
    @ApiResponse(responseCode = "404", description = "Выгрузка недоступна")
    @GetMapping("/exports/{id}/download")
    public ResponseEntity<Resource> downloadExport(@PathVariable("id") Long id) {
        return exportResponse(reportExportService.getExportForDownload(id));
    }

    private ResponseEntity<Resource> exportResponse(StoredReportExport export) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + export.fileName() + "\"")
                .contentType(MediaType.parseMediaType(EXCEL_CONTENT_TYPE))
                .body(new FileSystemResource(export.path()));
    }

}
