package com.gitlab.tirishin.temly.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CancelAccountClosureRequest(@NotNull @Pattern(regexp = "[0-9a-f]{64}") String token) {}
