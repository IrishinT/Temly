package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ResourceNotFoundException;
import com.gitlab.tirishin.temly.limits.LimitsProperties;
import com.gitlab.tirishin.temly.limits.LimitsService;
import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.projects.repo.ProjectRepository;
import com.gitlab.tirishin.temly.timer.repo.TimeEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.gitlab.tirishin.temly.common.exception.ErrorCode.*;

/**
 * Правила записей времени: интервалы, допустимые даты, суточный лимит и проект записи.
 */
@Component
@RequiredArgsConstructor
public class TimeEntryRules {

    // Нижняя граница времени записи: < 2000г запись не принимается, независимо от backdate.
    private static final Instant MIN_ENTRY_TIME = Instant.parse("2000-01-01T00:00:00Z");

    private final TimeEntryRepository timeEntryRepository;
    private final ProjectRepository projectRepository;
    private final LimitsService limitsService;
    private final LimitsProperties limits;

    /**
     * Проект записи: null допустим, иначе проект должен существовать в пространстве и не быть архивным
     */
    public ProjectEntity resolveProject(Long workspaceId, Long projectId) {
        if (projectId == null) {
            return null;
        }

        ProjectEntity project = projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PROJECT_NOT_FOUND,
                        String.format("Project id=%d not found in workspace id=%d", projectId, workspaceId)
                ));

        // Единый запрет на архивный проект или архивного клиента
        if (project.isArchived() || (project.getClient() != null && project.getClient().isArchived())) {
            throw new BadRequestException(
                    PROJECT_ARCHIVED,
                    "Cannot track time to an archived project"
            );
        }

        return project;
    }

    public void validateTimeInterval(Instant start, Instant end) {
        if (start != null && end != null && !end.isAfter(start)) {
            throw new BadRequestException(
                    INVALID_TIME_RANGE,
                    String.format("Validation failed: start time (%s) is after or equal to end time (%s)", start, end)
            );
        }
    }

    /**
     * Проверяет, что время записи не раньше 2000 года и не в будущем.
     * Допуск в минуту на расхождение часов клиента и сервера.
     */
    public void requireValidEntryTime(Instant time) {
        if (time.isBefore(MIN_ENTRY_TIME)) {
            throw new BadRequestException(
                    ENTRY_TOO_OLD,
                    String.format("Time %s is before %s", time, MIN_ENTRY_TIME)
            );
        }
        if (time.isAfter(Instant.now().plus(Duration.ofMinutes(1)))) {
            throw new BadRequestException(
                    ENTRY_IN_FUTURE,
                    String.format("Time %s is in the future", time)
            );
        }
    }

    /**
     * Проверяет суточный лимит записей пользователя во всех пространствах.
     * Сутки считаются по UTC от даты начала записи.
     */
    public void requireDailyEntriesLimit(Long userId, Instant startTime) {
        Instant dayStart = startTime.truncatedTo(ChronoUnit.DAYS);

        limitsService.requireBelow(limits.maxEntriesPerUserPerDay(),
                () -> timeEntryRepository.countByUserIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        userId, dayStart, dayStart.plus(1, ChronoUnit.DAYS)),
                DAILY_ENTRIES_LIMIT_REACHED);
    }

    public long calculateDurationInSeconds(Instant start, Instant end) {
        return Duration.between(start, end).toSeconds();
    }
}
