package com.gitlab.tirishin.temly.controllers;

import com.gitlab.tirishin.temly.models.tags.TagRequest;
import com.gitlab.tirishin.temly.models.tags.TagResponse;
import com.gitlab.tirishin.temly.services.TagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Tags", description = "Управление тегами рабочего пространства")
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(
            summary = "Создать тег",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PostMapping
    public ResponseEntity<@NonNull TagResponse> createTag(@Valid @RequestBody TagRequest request) {
        TagResponse response = tagService.createTag(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Получить список всех тегов пространства",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping
    public ResponseEntity<@NonNull List<TagResponse>> getAllTags() {
        return ResponseEntity.ok(tagService.getAllTags());
    }

    @Operation(
            summary = "Получить тег по ID",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @GetMapping("/{id}")
    public ResponseEntity<@NonNull TagResponse> getTagById(@PathVariable Long id) {
        return ResponseEntity.ok(tagService.getTagById(id));
    }

    @Operation(
            summary = "Редактировать тег",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @PutMapping("/{id}")
    public ResponseEntity<@NonNull TagResponse> updateTag(
            @PathVariable Long id,
            @Valid @RequestBody TagRequest request
    ) {
        return ResponseEntity.ok(tagService.updateTag(id, request));
    }

    @Operation(
            summary = "Удалить тег",
            parameters = {
                    @Parameter(
                            name = "X-Workspace-Id",
                            description = "Идентификатор рабочего пространства",
                            required = true,
                            in = ParameterIn.HEADER,
                            example = "1",
                            schema = @Schema(type = "integer", format = "int64")
                    )
            }
    )
    @DeleteMapping("/{id}")
    public ResponseEntity<@NonNull Void> deleteTag(@PathVariable Long id) {
        tagService.deleteTag(id);
        return ResponseEntity.noContent().build();
    }
}