package com.gitlab.tirishin.temly.mail;

import com.gitlab.tirishin.temly.user.dto.AccountClosureRequest.Action;

public record ClosureWorkspaceDecision(String workspaceName, Action action, String successorName) {}
