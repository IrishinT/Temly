package com.gitlab.tirishin.temly.timer.helper;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.projects.entity.ClientEntity;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.tag.TagEntity;
import com.gitlab.tirishin.temly.tag.dto.TagResponse;
import com.gitlab.tirishin.temly.timer.dto.TimeEntryGroupDto;
import com.gitlab.tirishin.temly.timer.dto.WeekDayDto;
import com.gitlab.tirishin.temly.timer.dto.WeekSummaryResponse;
import com.gitlab.tirishin.temly.timer.dto.WeekTimeEntryItemDto;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;
import com.gitlab.tirishin.temly.user.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WeekSummaryCalculatorTest {

    private WeekSummaryCalculator calculator;
    private final ZoneId zoneId = ZoneId.of("UTC");

    private ClientEntity testClient;
    private ProjectEntity testProject;
    private TagEntity backendTag;
    private TagEntity frontendTag;
    private UserEntity testUser;

    @BeforeEach
    void setUp() {
        calculator = new WeekSummaryCalculator();

        testUser = UserEntity.builder().id(1L).email("dev@temly.com").build();

        testClient = ClientEntity.builder()
                .id(10L)
                .name("Acme Corp")
                .color(PaletteColor.COLOR_01)
                .build();

        testProject = ProjectEntity.builder()
                .id(100L)
                .name("Temly Core")
                .client(testClient)
                .build();

        backendTag = TagEntity.builder()
                .id(1L)
                .name("backend")
                .color(PaletteColor.COLOR_02)
                .build();

        frontendTag = TagEntity.builder()
                .id(2L)
                .name("frontend")
                .color(PaletteColor.COLOR_03)
                .build();
    }

    @Test
    void shouldMergeEntriesIntoSameGroupWhenDescriptionProjectAndTagsMatch() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        Instant start1 = monday.atTime(9, 0).atZone(zoneId).toInstant();
        Instant end1 = monday.atTime(10, 0).atZone(zoneId).toInstant();

        Instant start2 = monday.atTime(14, 0).atZone(zoneId).toInstant();
        Instant end2 = monday.atTime(16, 0).atZone(zoneId).toInstant();

        TimeEntryEntity entry1 = TimeEntryEntity.builder()
                .id(1L)
                .user(testUser)
                .project(testProject)
                .description("Refactoring")
                .tags(Set.of(backendTag))
                .startTime(start1)
                .endTime(end1)
                .duration(3600L)
                .build();

        TimeEntryEntity entry2 = TimeEntryEntity.builder()
                .id(2L)
                .user(testUser)
                .project(testProject)
                .description("Refactoring")
                .tags(Set.of(backendTag))
                .startTime(start2)
                .endTime(end2)
                .duration(7200L)
                .build();

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(entry1, entry2), monday, sunday, zoneId, Instant.now()
        );

        WeekDayDto mondayDto = response.days().stream()
                .filter(d -> d.date().equals(monday))
                .findFirst()
                .orElseThrow();

        assertEquals(1, mondayDto.groups().size());
        TimeEntryGroupDto group = mondayDto.groups().getFirst();

        assertEquals(10800L, group.totalDurationSeconds());
        assertEquals("Refactoring", group.description());
        assertEquals(100L, group.projectId());
        assertEquals("Temly Core", group.projectName());
        assertEquals(10L, group.clientId());
        assertEquals("Acme Corp", group.clientName());
        assertEquals(PaletteColor.COLOR_01, group.clientColor());

        assertEquals(2, group.entries().size());
        assertEquals(2L, group.entries().get(0).id());
        assertEquals(1L, group.entries().get(1).id());
    }

    @Test
    void shouldHandleNullProjectAndEmptyTags() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        Instant start = monday.atTime(12, 0).atZone(zoneId).toInstant();
        Instant end = monday.atTime(12, 30).atZone(zoneId).toInstant();

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(1L)
                .user(testUser)
                .project(null)
                .description("Quick sync")
                .tags(Set.of())
                .startTime(start)
                .endTime(end)
                .duration(1800L)
                .build();

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(entry), monday, sunday, zoneId, Instant.now()
        );

        WeekDayDto mondayDto = response.days().stream()
                .filter(d -> d.date().equals(monday))
                .findFirst()
                .orElseThrow();

        TimeEntryGroupDto group = mondayDto.groups().getFirst();
        assertNull(group.projectId());
        assertNull(group.projectName());
        assertNull(group.clientId());
        assertTrue(group.tags().isEmpty());
        assertEquals("Quick sync:::null", group.groupKey());
    }

    @Test
    void shouldGenerateAll7DaysFromSundayToMonday() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(), monday, sunday, zoneId, Instant.now()
        );

        assertEquals(7, response.days().size());
        assertEquals(sunday, response.days().getFirst().date());
        assertEquals(DayOfWeek.SUNDAY.getValue(), response.days().getFirst().dayOfWeek());
        assertEquals(monday, response.days().getLast().date());
        assertEquals(DayOfWeek.MONDAY.getValue(), response.days().getLast().dayOfWeek());
        assertEquals(0L, response.weekTotalDurationSeconds());
    }

    @Test
    void shouldCalculateDaysOffsetForOvernightEntryWithoutSplittingInWeek() {
        LocalDate tuesday = LocalDate.of(2026, 9, 1);
        LocalDate wednesday = LocalDate.of(2026, 9, 2);

        Instant start = tuesday.atTime(23, 0).atZone(zoneId).toInstant();
        Instant end = wednesday.atTime(4, 0).atZone(zoneId).toInstant();

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(105L)
                .user(testUser)
                .project(testProject)
                .description("Overnight deploy")
                .startTime(start)
                .originalStartTime(start.minusSeconds(3600))
                .endTime(end)
                .duration(18000L)
                .build();

        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(entry), monday, sunday, zoneId, Instant.now()
        );

        WeekDayDto tuesdayDto = response.days().stream()
                .filter(d -> d.date().equals(tuesday))
                .findFirst()
                .orElseThrow();

        WeekDayDto wednesdayDto = response.days().stream()
                .filter(d -> d.date().equals(wednesday))
                .findFirst()
                .orElseThrow();

        assertEquals(18000L, tuesdayDto.totalDurationSeconds());
        assertEquals(0L, wednesdayDto.totalDurationSeconds());

        WeekTimeEntryItemDto item = tuesdayDto.groups().getFirst().entries().getFirst();
        assertEquals(entry.getOriginalStartTime(), item.originalStartTime());
        assertEquals(1, item.daysOffset());
        assertFalse(item.isRunning());
    }

    @Test
    void shouldHandleRunningTimerCorrectly() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        Instant start = monday.atTime(10, 0).atZone(zoneId).toInstant();
        Instant simulatedNow = monday.atTime(10, 45).atZone(zoneId).toInstant();

        TimeEntryEntity runningEntry = TimeEntryEntity.builder()
                .id(999L)
                .user(testUser)
                .project(testProject)
                .description("Live meeting")
                .startTime(start)
                .endTime(null)
                .duration(null)
                .build();

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(runningEntry), monday, sunday, zoneId, simulatedNow
        );

        WeekDayDto mondayDto = response.days().stream()
                .filter(d -> d.date().equals(monday))
                .findFirst()
                .orElseThrow();

        assertEquals(2700L, mondayDto.totalDurationSeconds());
        WeekTimeEntryItemDto item = mondayDto.groups().getFirst().entries().getFirst();
        assertTrue(item.isRunning());
        assertEquals(2700L, item.durationSeconds());
    }

    @Test
    void shouldRetainArchivedProjectDetailsAndFlagInWeekSummary() {
        LocalDate monday = LocalDate.of(2026, 8, 31);
        LocalDate sunday = LocalDate.of(2026, 9, 6);

        ProjectEntity archivedProject = ProjectEntity.builder()
                .id(200L)
                .name("Legacy Project")
                .client(testClient)
                .isArchived(true)
                .build();

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(99L)
                .user(testUser)
                .project(archivedProject)
                .description("Maintenance")
                .startTime(monday.atTime(10, 0).atZone(zoneId).toInstant())
                .endTime(monday.atTime(11, 0).atZone(zoneId).toInstant())
                .duration(3600L)
                .build();

        WeekSummaryResponse response = calculator.calculateWeek(
                List.of(entry), monday, sunday, zoneId, Instant.now()
        );

        WeekDayDto mondayDto = response.days().stream()
                .filter(d -> d.date().equals(monday))
                .findFirst()
                .orElseThrow();

        TimeEntryGroupDto group = mondayDto.groups().getFirst();
        assertEquals(200L, group.projectId());
        assertEquals("Legacy Project", group.projectName());
        assertTrue(group.isProjectArchived());

        WeekTimeEntryItemDto item = group.entries().getFirst();
        assertEquals(200L, item.projectId());
        assertTrue(item.isProjectArchived());
    }
}
