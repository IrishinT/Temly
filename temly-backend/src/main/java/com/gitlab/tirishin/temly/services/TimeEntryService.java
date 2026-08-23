package com.gitlab.tirishin.temly.services;

import com.gitlab.tirishin.temly.entities.ProjectEntity;
import com.gitlab.tirishin.temly.entities.TimeEntryEntity;
import com.gitlab.tirishin.temly.entities.UserEntity;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.exceptions.DuplicateResourceException;
import com.gitlab.tirishin.temly.exceptions.ResourceNotFoundException;
import com.gitlab.tirishin.temly.models.dto.timer.CreateTimeEntryRequest;
import com.gitlab.tirishin.temly.models.dto.timer.StartTimerRequest;
import com.gitlab.tirishin.temly.models.dto.timer.TimeEntryResponse;
import com.gitlab.tirishin.temly.models.dto.timer.UpdateTimeEntryRequest;
import com.gitlab.tirishin.temly.repo.ProjectRepository;
import com.gitlab.tirishin.temly.repo.TimeEntryRepository;
import com.gitlab.tirishin.temly.repo.UserRepository;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.gitlab.tirishin.temly.exceptions.ErrorCode.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TimeEntryService {

    private final TimeEntryRepository timeEntryRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;


    @Transactional
    public TimeEntryResponse startTimer(Long userId, StartTimerRequest request) {
        // Проверяем, нет ли уже запущенного таймера
        if (timeEntryRepository.existsByUserIdAndEndTimeIsNull(userId)) {
            throw new DuplicateResourceException(
                    TIMER_ALREADY_RUNNING,
                    "User id=" + userId + " already has a running timer."
            );
        }

        UserEntity userProxy = userRepository.getReferenceById(userId);
        ProjectEntity project = resolveProject(userId, request.projectId());

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .user(userProxy)
                .project(project)
                .description(request.description())
                .startTime(Instant.now())
                .endTime(null)
                .duration(null)
                .build();

        TimeEntryEntity saved = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(saved);
    }

    @Transactional
    public TimeEntryResponse stopTimer(Long userId) {
        TimeEntryEntity activeEntry = timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .orElseThrow(() -> new BadRequestException(
                        TIMER_NO_ACTIVE,
                        "No active timer found to stop for user id=" + userId
                ));

        Instant now = Instant.now();
        activeEntry.setEndTime(now);
        activeEntry.setDuration(calculateDurationInSeconds(activeEntry.getStartTime(), now));

        TimeEntryEntity updated = timeEntryRepository.save(activeEntry);
        return TimeEntryResponse.fromEntity(updated);
    }

    public Optional<TimeEntryResponse> getCurrentTimer(Long userId) {
        return timeEntryRepository.findByUserIdAndEndTimeIsNull(userId)
                .map(TimeEntryResponse::fromEntity);
    }

    @Transactional
    public TimeEntryResponse createManualEntry(Long userId, CreateTimeEntryRequest request) {
        validateTimeInterval(request.startTime(), request.endTime());

        UserEntity userProxy = userRepository.getReferenceById(userId);
        ProjectEntity project = resolveProject(userId, request.projectId());

        TimeEntryEntity entry = TimeEntryEntity.builder()
                .user(userProxy)
                .project(project)
                .description(request.description())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .duration(calculateDurationInSeconds(request.startTime(), request.endTime()))
                .build();

        TimeEntryEntity saved = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(saved);
    }

    public Page<@NonNull TimeEntryResponse> getAllEntries(Long userId, Pageable pageable) {
        return timeEntryRepository.findAllByUserIdOrderByStartTimeDesc(userId, pageable)
                .map(TimeEntryResponse::fromEntity);
    }

    public TimeEntryResponse getEntryById(Long userId, Long entryId) {
        TimeEntryEntity entry = findEntryOrThrow(userId, entryId);
        return TimeEntryResponse.fromEntity(entry);
    }

    @Transactional
    public TimeEntryResponse updateEntry(Long userId, Long entryId, UpdateTimeEntryRequest request) {
        TimeEntryEntity entry = findEntryOrThrow(userId, entryId);

        // Обновляем описание, если передано
        if (request.description() != null) {
            entry.setDescription(request.description());
        }

        // Обновляем проект, если передан
        if (request.projectId() != null) {
            entry.setProject(resolveProject(userId, request.projectId()));
        } else {
            entry.setProject(null);
        }

        // Обновляем временные границы
        Instant newStart = request.startTime() != null ? request.startTime() : entry.getStartTime();
        Instant newEnd = request.endTime() != null ? request.endTime() : entry.getEndTime();

        if (newEnd != null) {
            validateTimeInterval(newStart, newEnd);
            entry.setDuration(calculateDurationInSeconds(newStart, newEnd));
        }

        entry.setStartTime(newStart);
        entry.setEndTime(newEnd);

        TimeEntryEntity updated = timeEntryRepository.save(entry);
        return TimeEntryResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteEntry(Long userId, Long entryId) {
        TimeEntryEntity entry = findEntryOrThrow(userId, entryId);
        timeEntryRepository.delete(entry);
    }

    public List<TimeEntryResponse> getEntriesForPeriod(Long userId, Instant from, Instant to) {
        validateTimeInterval(from, to);
        return timeEntryRepository.findAllByUserIdAndPeriodWithProject(userId, from, to)
                .stream()
                .map(TimeEntryResponse::fromEntity)
                .toList();
    }

    private TimeEntryEntity findEntryOrThrow(Long userId, Long entryId) {
        return timeEntryRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        TIME_ENTRY_NOT_FOUND,
                        String.format("Time entry id=%d not found for user id=%d", entryId, userId)
                ));
    }

    private ProjectEntity resolveProject(Long userId, Long projectId) {
        if (projectId == null) {
            return null;
        }
        return projectRepository.findByIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PROJECT_NOT_FOUND,
                        String.format("Project id=%d not found for user id=%d", projectId, userId)
                ));
    }

    private void validateTimeInterval(Instant start, Instant end) {
        if (start != null && end != null && !end.isAfter(start)) {
            throw new BadRequestException(
                    INVALID_TIME_RANGE,
                    String.format("Validation failed: start time (%s) is after or equal to end time (%s)", start, end)
            );
        }
    }

    private long calculateDurationInSeconds(Instant start, Instant end) {
        return Duration.between(start, end).toSeconds();
    }


}
