package com.gitlab.tirishin.temly.services.helpers;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.models.dto.teamactivity.HourlyPulseDto;
import com.gitlab.tirishin.temly.models.dto.teamactivity.ProjectShareDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TeamActivityCalculatorTest {

    private TeamActivityCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new TeamActivityCalculator();
    }

    @Test
    void shouldCalculateHourlyPulseCorrectly() {
        ZoneId zoneId = ZoneId.of("UTC");
        ZonedDateTime startOfDay = ZonedDateTime.now(zoneId).truncatedTo(ChronoUnit.DAYS);
        Instant now = startOfDay.plusHours(12).toInstant();

        UserEntity user = UserEntity.builder().id(1L).email("dev@test.com").build();
        TimeEntryEntity entry = TimeEntryEntity.builder()
                .id(1L)
                .user(user)
                .startTime(startOfDay.plusHours(2).toInstant())
                .endTime(startOfDay.plusHours(4).toInstant()) // 2 часа = 7200 сек
                .build();

        List<HourlyPulseDto> pulse = calculator.calculateHourlyPulse(List.of(entry), startOfDay, now);

        assertEquals(24, pulse.size());
        assertEquals(3600, pulse.get(2).totalSeconds()); // 2-й час
        assertEquals(3600, pulse.get(3).totalSeconds()); // 3-й час
        assertEquals(0, pulse.get(0).totalSeconds());
    }

    @Test
    void shouldCalculateProjectShareWithNullProjectSafely() {
        Instant startOfToday = Instant.now().minus(Duration.ofHours(5));
        Instant now = Instant.now();

        TimeEntryEntity entryWithoutProject = TimeEntryEntity.builder()
                .startTime(now.minusSeconds(1000))
                .endTime(now)
                .project(null)
                .build();

        List<ProjectShareDto> shares = calculator.calculateProjectShare(
                List.of(entryWithoutProject), startOfToday, now
        );

        assertEquals(1, shares.size());
        assertNull(shares.getFirst().projectId());
        assertNull(shares.getFirst().projectName());
        assertEquals(100.0, shares.getFirst().percentage());
    }
}