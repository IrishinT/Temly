package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.entities.WorkspaceRole;
import com.gitlab.tirishin.temly.exceptions.BadRequestException;
import com.gitlab.tirishin.temly.exceptions.ErrorCode;

public class WorkspaceContextHolder {

    private static final ThreadLocal<WorkspaceContext> CONTEXT = new ThreadLocal<>();

    private WorkspaceContextHolder() {}

    public static void setContext(WorkspaceContext context) {
        CONTEXT.set(context);
    }

    public static WorkspaceContext getContext() {
        return CONTEXT.get();
    }

    public static Long getWorkspaceId() {
        WorkspaceContext context = CONTEXT.get();
        return context != null ? context.workspaceId() : null;
    }

    public static Long getRequiredWorkspaceId() {
        Long workspaceId = getWorkspaceId();
        if (workspaceId == null) {
            throw new BadRequestException(
                    ErrorCode.WORKSPACE_HEADER_MISSING,
                    "Workspace context is not set for current thread"
            );
        }
        return workspaceId;
    }

    public static WorkspaceRole getRole() {
        WorkspaceContext context = CONTEXT.get();
        return context != null ? context.role() : null;
    }

    /**
     * Обязательная очистка потока после завершения HTTP-запроса,
     * чтобы избежать утечек памяти в пуле потоков Tomcat.
     */
    public static void clear() {
        CONTEXT.remove();
    }
}