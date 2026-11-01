package com.gitlab.tirishin.temly.tag.dto;

import com.gitlab.tirishin.temly.common.PaletteColor;
import com.gitlab.tirishin.temly.tag.TagEntity;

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