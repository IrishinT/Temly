package com.gitlab.tirishin.temly.analytics.controller;

import com.gitlab.tirishin.temly.analytics.dto.report.InvoiceEstimateRequest;
import com.gitlab.tirishin.temly.analytics.service.InvoiceEstimateService;
import com.gitlab.tirishin.temly.security.SecurityUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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

@Tag(name = "Invoices", description = "Модуль подготовки счётов")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class InvoiceController {

    private static final String EXCEL_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final InvoiceEstimateService invoiceEstimateService;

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
    @ApiResponse(responseCode = "503", description = "Сервис временно недоступен")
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

}
