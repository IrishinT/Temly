package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.entities.WorkspaceRole;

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