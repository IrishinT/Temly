package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.dto.timer.CreateTimeEntryRequest;
import com.gitlab.tirishin.temly.models.dto.timer.StartTimerRequest;
import com.gitlab.tirishin.temly.models.dto.timer.TimeEntryResponse;
import com.gitlab.tirishin.temly.models.dto.timer.UpdateTimeEntryRequest;
import com.gitlab.tirishin.temly.security.SecurityUser;
import com.gitlab.tirishin.temly.services.TimeEntryService;
import jakarta.annotation.Nonnull;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/timer")
@RequiredArgsConstructor
public class TimeEntryController {

    private final TimeEntryService timeEntryService;

    /**
     * Запустить таймер в текущем пространстве
     */
    @PostMapping("/start")
    public ResponseEntity<@NonNull TimeEntryResponse> startTimer(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody StartTimerRequest request
    ) {
        TimeEntryResponse response = timeEntryService.startTimer(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Остановить активный таймер
     */
    @PostMapping("/stop")
    public ResponseEntity<@NonNull TimeEntryResponse> stopTimer(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        TimeEntryResponse response = timeEntryService.stopTimer(currentUser.getId());
        return ResponseEntity.ok(response);
    }

    /**
     * Получить активный таймер пользователя
     */
    @GetMapping("/get")
    public ResponseEntity<@NonNull TimeEntryResponse> getCurrentTimer(
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        return timeEntryService.getCurrentTimer(currentUser.getId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Создать запись времени вручную в текущем пространстве
     */
    @PostMapping("/create")
    public ResponseEntity<@NonNull TimeEntryResponse> createEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @Valid @RequestBody CreateTimeEntryRequest request
    ) {
        TimeEntryResponse response = timeEntryService.createManualEntry(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Получить историю записей текущего пользователя в текущем пространстве
     */
    @GetMapping
    public ResponseEntity<@NonNull Page<@NonNull TimeEntryResponse>> getAllEntries(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PageableDefault(size = 20, sort = "startTime", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<@NonNull TimeEntryResponse> response = timeEntryService.getAllEntries(currentUser.getId(), pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить запись времени по ее ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull TimeEntryResponse> getEntryById(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        TimeEntryResponse response = timeEntryService.getEntryById(currentUser.getId(), id);
        return ResponseEntity.ok(response);
    }

    /**
     * Получить записи за интервал дат для текущего пользователя в текущем пространстве
     */
    @GetMapping("/period")
    public ResponseEntity<@NonNull List<TimeEntryResponse>> getEntriesForPeriod(
            @AuthenticationPrincipal SecurityUser currentUser,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        List<TimeEntryResponse> response = timeEntryService.getEntriesForPeriod(currentUser.getId(), from, to);
        return ResponseEntity.ok(response);
    }

    /**
     * Редактировать запись времени
     */
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull TimeEntryResponse> updateEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTimeEntryRequest request
    ) {
        TimeEntryResponse response = timeEntryService.updateEntry(currentUser.getId(), id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Удалить запись времени
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteEntry(
            @AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id
    ) {
        timeEntryService.deleteEntry(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }



}
