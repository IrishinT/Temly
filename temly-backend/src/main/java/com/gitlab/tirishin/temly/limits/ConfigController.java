package com.gitlab.tirishin.temly.limits;

import com.gitlab.tirishin.temly.limits.dto.ConfigResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Config", description = "Публичные настройки инстанса")
@RestController
@RequestMapping("/api/v1/config")
@RequiredArgsConstructor
public class ConfigController {

    private final LimitsService limitsService;

    @Operation(summary = "Получить публичные настройки инстанса")
    @GetMapping
    public ResponseEntity<@NonNull ConfigResponse> getConfig() {
        return ResponseEntity.ok(limitsService.getPublicConfig());
    }
}
