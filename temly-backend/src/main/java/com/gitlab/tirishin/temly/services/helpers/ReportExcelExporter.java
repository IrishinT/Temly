package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.TagEntity;
import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ReportExcelExporter {

    private static final String[] HEADERS = {
            "Date",
            "User",
            "Client",
            "Project",
            "Tags",
            "Description",
            "Start Time",
            "End Time",
            "Duration (HH:mm:ss)",
            "Hours (dec)"
    };

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public byte[] exportToExcel(List<TimeEntryEntity> entries, ZoneId zoneId) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Time Entries");
            CellStyle headerStyle = createHeaderStyle(workbook);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (TimeEntryEntity entry : entries) {
                Row row = sheet.createRow(rowIndex++);
                long duration = AnalyticsUtils.getEffectiveDuration(entry);

                String dateStr = entry.getStartTime().atZone(zoneId).toLocalDate().toString();
                String userName = entry.getUser().getFullName();

                String clientName = (entry.getProject() != null && entry.getProject().getClient() != null)
                        ? entry.getProject().getClient().getName()
                        : "";
                String projectName = entry.getProject() != null ? entry.getProject().getName() : "-";

                String tags = (entry.getTags() != null && !entry.getTags().isEmpty())
                        ? entry.getTags().stream().map(TagEntity::getName).collect(Collectors.joining(", "))
                        : "";

                String description = entry.getDescription() != null && !entry.getDescription().isBlank()
                        ? entry.getDescription().trim()
                        : "";
                String startTimeStr = entry.getStartTime().atZone(zoneId).format(TIME_FORMATTER);
                String endTimeStr = entry.getEndTime() != null
                        ? entry.getEndTime().atZone(zoneId).format(TIME_FORMATTER)
                        : "";

                row.createCell(0).setCellValue(dateStr);
                row.createCell(1).setCellValue(userName);
                row.createCell(2).setCellValue(clientName);
                row.createCell(3).setCellValue(projectName);
                row.createCell(4).setCellValue(tags);
                row.createCell(5).setCellValue(description);
                row.createCell(6).setCellValue(startTimeStr);
                row.createCell(7).setCellValue(endTimeStr);
                row.createCell(8).setCellValue(formatDuration(duration));
                row.createCell(9).setCellValue(formatHoursDecimal(duration));
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.max(sheet.getColumnWidth(i) + 800, 3000));
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private String formatDuration(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private double formatHoursDecimal(long totalSeconds) {
        return Math.round(((double) totalSeconds / 3600.0) * 100.0) / 100.0;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }
}