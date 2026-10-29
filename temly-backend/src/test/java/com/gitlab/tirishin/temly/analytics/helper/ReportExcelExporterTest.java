package com.gitlab.tirishin.temly.analytics.helper;

import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportExcelExporterTest {

    private final ReportExcelExporter exporter = new ReportExcelExporter();

    @Test
    void shouldWriteHeaderAndOneRowPerEntry() throws IOException {
        UserEntity user = UserEntity.builder().firstName("Иван").lastName("Петров").build();
        Instant start = Instant.parse("2026-10-01T09:00:00Z");
        TagEntity tag = TagEntity.builder().name("разработка").build();
        List<TimeEntryEntity> entries = List.of(
                TimeEntryEntity.builder().user(user).startTime(start)
                        .endTime(start.plusSeconds(3600)).duration(3600L)
                        .description("Вёрстка главной").tags(java.util.Set.of(tag)).build(),
                TimeEntryEntity.builder().user(user).startTime(start.plusSeconds(7200))
                        .endTime(start.plusSeconds(9000)).duration(1800L).build());

        List<List<String>> rows = readRows(exporter.exportToExcel(entries, ZoneId.of("UTC")));

        assertEquals(3, rows.size());
        assertEquals("Date", rows.get(0).get(0));
        assertEquals("Иван Петров", rows.get(1).get(1));
        assertEquals("Вёрстка главной", rows.get(1).get(5));
        assertEquals("разработка", rows.get(1).get(4));
        assertEquals("01:00:00", rows.get(1).get(8));
        assertEquals("1.0", rows.get(1).get(9));
        assertEquals("-", rows.get(2).get(3));
        assertEquals("", rows.get(2).get(4));
        assertEquals("0.5", rows.get(2).get(9));
    }

    @Test
    void shouldKeepAllRowsInOrderWhenExportSpansSeveralFlushes() throws IOException {
        UserEntity user = UserEntity.builder().firstName("Мария").lastName("Соколова").build();
        Instant start = Instant.parse("2026-10-01T09:00:00Z");
        List<TimeEntryEntity> entries = new ArrayList<>();
        for (int i = 0; i < 3000; i++) {
            entries.add(TimeEntryEntity.builder().user(user).startTime(start.plusSeconds(i * 60L))
                    .endTime(start.plusSeconds(i * 60L + 60)).duration(60L)
                    .description("Задача " + i).build());
        }

        List<List<String>> rows = readRows(exporter.exportToExcel(entries, ZoneId.of("UTC")));

        assertEquals(3001, rows.size());
        assertEquals("Задача 0", rows.get(1).get(5));
        assertEquals("Задача 1500", rows.get(1501).get(5));
        assertEquals("Задача 2999", rows.get(3000).get(5));
    }

    @Test
    void shouldHandleRunningEntryWithoutEndTime() throws IOException {
        UserEntity user = UserEntity.builder().firstName("Ольга").lastName("Кузнецова").build();
        List<TimeEntryEntity> entries = List.of(
                TimeEntryEntity.builder().user(user).startTime(Instant.parse("2026-10-01T09:00:00Z"))
                        .endTime(null).duration(null).build());

        List<List<String>> rows = readRows(exporter.exportToExcel(entries, ZoneId.of("UTC")));

        assertEquals(2, rows.size());
        assertEquals("", rows.get(1).get(7));
    }

    private List<List<String>> readRows(byte[] bytes) throws IOException {
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(bytes));
             Stream<Row> rows = workbook.getFirstSheet().openStream()) {
            return rows.map(row -> {
                List<String> cells = new ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    cells.add(row.getCellText(i));
                }
                return cells;
            }).collect(Collectors.toList());
        }
    }
}
