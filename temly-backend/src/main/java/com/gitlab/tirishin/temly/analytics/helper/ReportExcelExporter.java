package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.analytics.dto.report.ReportColumn;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportDurationFormatter;
import com.gitlab.tirishin.temly.analytics.dto.report.ReportExportSettings;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class ReportExcelExporter {

    private static final List<ReportColumn> DEFAULT_COLUMNS = List.of(
            ReportColumn.DATE,
            ReportColumn.USER,
            ReportColumn.CLIENT,
            ReportColumn.PROJECT,
            ReportColumn.TAGS,
            ReportColumn.DESCRIPTION,
            ReportColumn.START_TIME,
            ReportColumn.END_TIME,
            ReportColumn.DURATION_TIME,
            ReportColumn.DURATION_DEC
    );

    // Сколько строк держать в памяти до сброса в выходной поток
    private static final int FLUSH_EVERY = 1000;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public byte[] exportToExcel(List<TimeEntryEntity> entries, ZoneId zoneId) throws IOException {
        return exportToExcel(entries, zoneId, new ReportExportSettings(
                DEFAULT_COLUMNS,
                ReportDurationFormatter.PADDED_HOURS_MINUTES_SECONDS
        ));
    }

    public byte[] exportToExcel(List<TimeEntryEntity> entries, ZoneId zoneId, ReportExportSettings settings) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeToExcel(entries, zoneId, settings, out);
        return out.toByteArray();
    }

    public void writeToExcel(
            List<TimeEntryEntity> entries,
            ZoneId zoneId,
            ReportExportSettings settings,
            OutputStream out
    ) throws IOException {
        List<ReportColumn> columns = settings == null || settings.includedColumns() == null || settings.includedColumns().isEmpty()
                ? DEFAULT_COLUMNS
                : settings.includedColumns();
        ReportDurationFormatter durationFormatter = settings != null && settings.durationFormatter() != null
                ? settings.durationFormatter()
                : ReportDurationFormatter.PADDED_HOURS_MINUTES_SECONDS;
        try (Workbook workbook = new Workbook(out, "Temly", "1.0")) {
            Worksheet sheet = workbook.newWorksheet("Time Entries");

            for (int i = 0; i < columns.size(); i++) {
                ReportColumn column = columns.get(i);
                sheet.width(i, columnWidth(column));
                sheet.inlineString(0, i, header(column, durationFormatter));
            }
            sheet.range(0, 0, 0, columns.size() - 1).style().bold().set();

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

                for (int columnIndex = 0; columnIndex < columns.size(); columnIndex++) {
                    ReportColumn column = columns.get(columnIndex);
                    switch (column) {
                        case DATE -> sheet.inlineString(rowIndex, columnIndex, dateStr);
                        case USER -> sheet.inlineString(rowIndex, columnIndex, userName);
                        case CLIENT -> sheet.inlineString(rowIndex, columnIndex, clientName);
                        case PROJECT -> sheet.inlineString(rowIndex, columnIndex, projectName);
                        case TAGS -> sheet.inlineString(rowIndex, columnIndex, tags);
                        case DESCRIPTION -> sheet.inlineString(rowIndex, columnIndex, description);
                        case START_TIME -> sheet.inlineString(rowIndex, columnIndex, startTimeStr);
                        case END_TIME -> sheet.inlineString(rowIndex, columnIndex, endTimeStr);
                        case DURATION_TIME -> sheet.inlineString(
                                rowIndex, columnIndex, formatDuration(duration, durationFormatter));
                        case DURATION_DEC -> sheet.value(rowIndex, columnIndex, formatHoursDecimal(duration));
                    }
                }

                rowIndex++;
                if (rowIndex % FLUSH_EVERY == 0) {
                    sheet.flush();
                }
            }
        }
    }

    private String formatDuration(long totalSeconds, ReportDurationFormatter formatter) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return switch (formatter) {
            case HOURS_MINUTES -> String.format(Locale.ROOT, "%d:%02d", hours, minutes);
            case HOURS_MINUTES_SECONDS -> String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds);
            case PADDED_HOURS_MINUTES -> String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
            case PADDED_HOURS_MINUTES_SECONDS -> String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
        };
    }

    private double formatHoursDecimal(long totalSeconds) {
        return Math.round(((double) totalSeconds / 3600.0) * 100.0) / 100.0;
    }

    private String header(ReportColumn column, ReportDurationFormatter formatter) {
        return switch (column) {
            case DATE -> "Date";
            case USER -> "User";
            case CLIENT -> "Client";
            case PROJECT -> "Project";
            case TAGS -> "Tags";
            case DESCRIPTION -> "Description";
            case START_TIME -> "Start Time";
            case END_TIME -> "End Time";
            case DURATION_TIME -> "Duration (" + formatter.getExcelFormat() + ")";
            case DURATION_DEC -> "Hours (dec)";
        };
    }

    private double columnWidth(ReportColumn column) {
        return switch (column) {
            case DATE -> 14;
            case USER, CLIENT, PROJECT, TAGS -> 24;
            case DESCRIPTION -> 48;
            case START_TIME, END_TIME -> 12;
            case DURATION_TIME -> 16;
            case DURATION_DEC -> 12;
        };
    }
}
