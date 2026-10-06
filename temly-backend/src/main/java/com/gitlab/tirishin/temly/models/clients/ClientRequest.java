package com.gitlab.tirishin.temly.models.clients;

import com.gitlab.tirishin.temly.entities.PaletteColor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClientRequest(
        @NotBlank(message = "Client name is required")
        @Size(min = 1, max = 100, message = "Client name must be between 1 and 100 characters")
        String name,

        @NotNull(message = "Color is required")
        PaletteColor color,

        @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
        String notes
) {}