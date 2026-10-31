package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.limits.dto.LimitsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Limits", description = "Ограничения, которые пользователь видит в работе")
@RestController
@RequestMapping("/api/v1/limits")
@RequiredArgsConstructor
public class LimitsController {

    private final LimitsService limitsService;

    @Operation(summary = "Получить ограничения, которые действуют для текущего пользователя")
    @GetMapping
    public ResponseEntity<@NonNull LimitsResponse> getLimits() {
        return ResponseEntity.ok(limitsService.getUserLimits());
    }
}
