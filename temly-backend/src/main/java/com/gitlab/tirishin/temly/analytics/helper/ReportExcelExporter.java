package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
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

    // Ширина колонок в символах
    private static final double[] COLUMN_WIDTHS = {14, 24, 24, 24, 24, 48, 12, 12, 16, 12};

    // Сколько строк держать в памяти до сброса в выходной поток
    private static final int FLUSH_EVERY = 1000;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public byte[] exportToExcel(List<TimeEntryEntity> entries, ZoneId zoneId) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(out, "Temly", "1.0")) {
            Worksheet sheet = workbook.newWorksheet("Time Entries");

            // Ширины и стили задаём до первого flush()
            for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
                sheet.width(i, COLUMN_WIDTHS[i]);
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.inlineString(0, i, HEADERS[i]);
            }
            sheet.range(0, 0, 0, HEADERS.length - 1).style().bold().set();

            int rowIndex = 1;
            for (TimeEntryEntity entry : entries) {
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

                // inlineString не копит строки в общей таблице, поэтому память не растёт с числом уникальных значений
                sheet.inlineString(rowIndex, 0, dateStr);
                sheet.inlineString(rowIndex, 1, userName);
                sheet.inlineString(rowIndex, 2, clientName);
                sheet.inlineString(rowIndex, 3, projectName);
                sheet.inlineString(rowIndex, 4, tags);
                sheet.inlineString(rowIndex, 5, description);
                sheet.inlineString(rowIndex, 6, startTimeStr);
                sheet.inlineString(rowIndex, 7, endTimeStr);
                sheet.inlineString(rowIndex, 8, formatDuration(duration));
                sheet.value(rowIndex, 9, formatHoursDecimal(duration));

                rowIndex++;
                if (rowIndex % FLUSH_EVERY == 0) {
                    sheet.flush();
                }
            }
        }
        return out.toByteArray();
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
}
