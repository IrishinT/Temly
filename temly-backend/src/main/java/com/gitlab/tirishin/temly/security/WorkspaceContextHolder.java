package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.workspace.entity.WorkspacePermission;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceRole;


// TODO: При усложнении логики авторизации рассмотреть выделение проверок полномочий в отдельный класс.
/**
 * Хранит контекст текущего рабочего пространства в рамках потока.
 * <p>
 * Контекст устанавливается WorkspaceContextFilter и очищается
 * после завершения обработки запроса.
 * <p>
 * Не передаётся автоматически в другие потоки.
 * При выполнении фоновых задач необходимые данные пространства
 * следует передавать явно.
 */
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

    // TODO: Разделить отсутствие заголовка рабочего пространства и отсутствие уже сформированного контекста.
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
     * Проверка наличия права у роли текущего участника воркспейса
     */
    public static boolean hasPermission(WorkspacePermission permission) {
        WorkspaceRole role = getRole();
        return role != null && role.hasPermission(permission);
    }

    /**
     * Доступ к данным других участников в отчётах и дашборде.
     * В личном пространстве участник один, командных данных там нет.
     */
    public static boolean canViewTeamReports() {
        WorkspaceContext context = CONTEXT.get();
        return context != null && !context.personal() && hasPermission(WorkspacePermission.ALL_REPORTS_VIEW);
    }

    /**
     * Строгая проверка права: бросает AccessDeniedException, если права нет
     */
    public static void requirePermission(WorkspacePermission permission) {
        if (!hasPermission(permission)) {
            throw new AccessDeniedException(
                    ErrorCode.ACCESS_DENIED,
                    String.format("Current role [%s] does not have required permission [%s]", getRole(), permission)
            );
        }
    }

    /**
     * Очищает контекст после завершения запроса.
     * Предотвращает сохранение данных предыдущего запроса
     * при повторном использовании потока.
     */
    public static void clear() {
        CONTEXT.remove();
    }
}