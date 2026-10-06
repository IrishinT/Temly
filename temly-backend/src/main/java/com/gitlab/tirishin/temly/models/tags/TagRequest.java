package com.gitlab.tirishin.temly.models.tags;

import com.gitlab.tirishin.temly.entities.PaletteColor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TagRequest(
        @NotBlank(message = "Tag name is required")
        @Size(min = 1, max = 50, message = "Tag name must be between 1 and 50 characters")
        String name,

        @NotNull(message = "Color is required")
        PaletteColor color
) {}