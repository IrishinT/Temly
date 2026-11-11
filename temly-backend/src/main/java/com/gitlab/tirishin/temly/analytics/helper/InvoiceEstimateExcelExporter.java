package com.gitlab.tirishin.temly.analytics.helper;

import lombok.RequiredArgsConstructor;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Excel-файл предварительного расчёта. Проект — раздел с промежуточным итогом по часам и сумме.
 * Денежные ячейки показывают валюту через формат числа, часы выводятся без валюты.
 * Суммы записаны числами, посчитанными на сервере: формулы без кэшированных значений показываются нулями до пересчёта.
 */
@Component
@RequiredArgsConstructor
public class InvoiceEstimateExcelExporter {

    private static final double[] COLUMN_WIDTHS = {44, 12, 18, 20};
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String HOURS_FORMAT = "#,##0.00";

    private final MessageSource messageSource;

    /**
     * Строка внутри проекта: описание (null значит «Без описания»)
     */
    public record Row(String description, BigDecimal hours, BigDecimal rate, BigDecimal amount) {}

    /**
     * Раздел проекта с промежуточным итогом. projectName null значит «Без проекта»
     */
    public record Section(String projectName, List<Row> rows, BigDecimal hours, BigDecimal amount) {}

    public record Document(
            LocalDate issueDate,
            LocalDate periodFrom,
            LocalDate periodTo,
            String sellerName,
            String sellerTaxId,
            String sellerAddress,
            String buyerName,
            String currency,
            List<Section> sections,
            BigDecimal totalHours,
            BigDecimal totalAmount
    ) {}

    public byte[] export(Document doc) throws IOException {
        String moneyFormat = "#,##0.00 \"" + doc.currency() + "\"";

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(out, "Temly", "1.0")) {
            Worksheet sheet = workbook.newWorksheet(msg("ESTIMATE_SHEET"));
            for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
                sheet.width(i, COLUMN_WIDTHS[i]);
            }

            int r = 0;
            sheet.inlineString(r, 0, msg("ESTIMATE_TITLE"));
            sheet.range(r, 0, r, 0).style().bold().set();
            r++;

            r = writeField(sheet, r, "ESTIMATE_ISSUE_DATE", doc.issueDate().format(DATE_FORMATTER));
            r = writeField(sheet, r, "ESTIMATE_SELLER", nullToEmpty(doc.sellerName()));
            r = writeField(sheet, r, "ESTIMATE_TAX_ID", nullToEmpty(doc.sellerTaxId()));
            r = writeField(sheet, r, "ESTIMATE_ADDRESS", nullToEmpty(doc.sellerAddress()));
            r = writeField(sheet, r, "ESTIMATE_PERIOD",
                    doc.periodFrom().format(DATE_FORMATTER) + " – " + doc.periodTo().format(DATE_FORMATTER));
            r = writeField(sheet, r, "ESTIMATE_BUYER", nullToEmpty(doc.buyerName()));
            r++;

            String[] headers = {msg("ESTIMATE_ITEM"), msg("ESTIMATE_HOURS"), msg("ESTIMATE_RATE"), msg("ESTIMATE_AMOUNT")};
            for (int i = 0; i < headers.length; i++) {
                sheet.inlineString(r, i, headers[i]);
            }
            sheet.range(r, 0, r, headers.length - 1).style().bold().set();
            r++;

            for (Section section : doc.sections()) {
                String projectName = section.projectName() != null ? section.projectName() : msg("ESTIMATE_NO_PROJECT");
                sheet.inlineString(r, 0, projectName);
                sheet.range(r, 0, r, 0).style().bold().set();
                r++;

                for (Row row : section.rows()) {
                    sheet.inlineString(r, 0, row.description() != null ? row.description() : msg("ESTIMATE_NO_DESCRIPTION"));
                    sheet.range(r, 0, r, 0).style().indent(1).set();
                    sheet.value(r, 1, row.hours());
                    sheet.range(r, 1, r, 1).style().format(HOURS_FORMAT).set();
                    sheet.value(r, 2, row.rate());
                    sheet.range(r, 2, r, 2).style().format(moneyFormat).set();
                    sheet.value(r, 3, row.amount());
                    sheet.range(r, 3, r, 3).style().format(moneyFormat).set();
                    r++;
                }

                sheet.inlineString(r, 0, msg("ESTIMATE_SECTION_TOTAL"));
                sheet.value(r, 1, section.hours());
                sheet.value(r, 3, section.amount());
                sheet.range(r, 0, r, 3).style().bold().set();
                sheet.range(r, 1, r, 1).style().format(HOURS_FORMAT).bold().set();
                sheet.range(r, 3, r, 3).style().format(moneyFormat).bold().set();
                r += 2;
            }

            sheet.inlineString(r, 0, msg("ESTIMATE_TOTAL"));
            sheet.value(r, 1, doc.totalHours());
            sheet.value(r, 3, doc.totalAmount());
            sheet.range(r, 0, r, 3).style().bold().set();
            sheet.range(r, 1, r, 1).style().format(HOURS_FORMAT).bold().set();
            sheet.range(r, 3, r, 3).style().format(moneyFormat).bold().set();
        }
        return out.toByteArray();
    }

    private int writeField(Worksheet sheet, int row, String labelKey, String value) {
        sheet.inlineString(row, 0, msg(labelKey));
        sheet.inlineString(row, 1, value);
        return row + 1;
    }

    private String msg(String key) {
        return messageSource.getMessage(key, null, LocaleContextHolder.getLocale());
    }

    private static String nullToEmpty(String value) {
        return Objects.toString(value, "");
    }
}
