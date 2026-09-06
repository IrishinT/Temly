package com.gitlab.tirishin.temly.models.tags;

import com.gitlab.tirishin.temly.entities.PaletteColor;
import com.gitlab.tirishin.temly.entities.TagEntity;

public record TagResponse(
        Long id,
        String name,
        PaletteColor color
) {
    public static TagResponse fromEntity(TagEntity entity) {
        return new TagResponse(
                entity.getId(),
                entity.getName(),
                entity.getColor()
        );
    }
}