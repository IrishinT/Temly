package com.gitlab.tirishin.temly.user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AccountClosureRequest(@NotNull List<@NotNull @Valid WorkspaceDecision> workspaces) {
    public enum Action { DELETE, TRANSFER }

    public record WorkspaceDecision(@NotNull Long workspaceId, @NotNull Action action, Long successorUserId) {}
}
