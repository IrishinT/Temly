package com.gitlab.tirishin.temly.analytics.controller;

import com.gitlab.tirishin.temly.analytics.dto.report.InvoiceEstimateRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportEntriesRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryRequest;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportSummaryResponse;
import com.gitlab.tirishin.temly.analytics.service.InvoiceEstimateService;
import com.gitlab.tirishin.temly.analytics.service.ReportService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryResponse;
import org.springframework.data.domain.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

    private static final String EXCEL_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportService reportService;
    private final InvoiceEstimateService invoiceEstimateService;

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
            @Valid @RequestBody ReportSummaryRequest request
    ) {
        byte[] excelBytes = reportService.exportSummaryReportToExcel(currentUser.getId(), request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"time-entries-report.xlsx\"")
                .contentType(MediaType.parseMediaType(EXCEL_CONTENT_TYPE))
                .body(excelBytes);
    }

    /**
     * Предварительный расчёт в Excel: записи по проектам, внутри проекта по описанию
     */
    @Operation(
            summary = "Предварительный расчёт в Excel (.xlsx)",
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
    @PostMapping("/invoice-estimate/excel")
    public ResponseEntity<byte[]> exportInvoiceEstimate(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody InvoiceEstimateRequest request
    ) {
        byte[] excelBytes = invoiceEstimateService.exportInvoiceEstimate(currentUser.getId(), request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-estimate.xlsx\"")
                .contentType(MediaType.parseMediaType(EXCEL_CONTENT_TYPE))
                .body(excelBytes);
    }

    @Operation(
            summary = "Постраничный список записей времени",
            description = "Записи всех участников пространства с фильтрами отчёта, без группировки. " +
                    "Доступно тем, кто видит отчёты (ALL_REPORTS_VIEW). Сортировка по началу, от новых к старым.",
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
            @ApiResponse(responseCode = "200", description = "Страница записей"),
            @ApiResponse(responseCode = "400", description = "Ошибка параметров: даты, размер страницы"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет права на просмотр отчётов (ALL_REPORTS_VIEW)")
    })
    @PostMapping("/entries")
    public ResponseEntity<@NonNull Page<@NonNull TimeEntryResponse>> getEntriesPage(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody ReportEntriesRequest request
    ) {
        Page<@NonNull TimeEntryResponse> response = reportService.generateEntriesPage(currentUser.getId(), request);
        return ResponseEntity.ok(response);
    }

}