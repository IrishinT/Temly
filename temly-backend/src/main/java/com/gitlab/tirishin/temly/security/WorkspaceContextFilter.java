package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.common.exception.AccessDeniedException;
import com.gitlab.tirishin.temly.common.exception.BadRequestException;
import com.gitlab.tirishin.temly.common.exception.ErrorCode;
import com.gitlab.tirishin.temly.workspace.entity.WorkspaceMemberEntity;
import com.gitlab.tirishin.temly.workspace.repo.WorkspaceMemberRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.Optional;

@Slf4j
@Component
public class WorkspaceContextFilter extends OncePerRequestFilter {

    public static final String WORKSPACE_HEADER = "X-Workspace-Id";

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final HandlerExceptionResolver resolver;

    public WorkspaceContextFilter(
            WorkspaceMemberRepository workspaceMemberRepository,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver
    ) {
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.resolver = resolver;
    }

    // TODO: Рассмотреть более явный способ определения эндпоинтов, которым не требуется контекст рабочего пространства.
    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        // Пропускаем preflight CORS-запросы от браузера
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }

        if (path.startsWith("/swagger-ui") ||
                path.startsWith("/v3/api-docs") || path.equals("/swagger-ui.html")) {
            return true;
        }

        // Пропускаем эндпоинты аутентификации, публичных настроек, личных ограничений и ошибок
        if (path.startsWith("/api/v1/auth/") || path.equals("/api/v1/config") || path.equals("/api/v1/limits")
                || path.startsWith("/error")) {
            return true;
        }

        if (path.equals("/api/v1/invitations/preview")
                || path.equals("/api/v1/invitations/accept")
                || path.equals("/api/v1/invitations/decline")) {
            return true;
        }

        // TODO: Проверить, не исключаются ли из фильтрации лишние эндпоинты из-за слишком широких условий startsWith().
        // Пропускаем глобальное управление самими воркспейсами (получить список моих спейсов или создать новый) + профиль пользователя
        return path.startsWith("/api/v1/workspaces") || path.startsWith("/api/v1/users");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) {

        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            // Проверяем контекст только если пользователь уже аутентифицирован по JWT
            if (authentication != null && authentication.getPrincipal() instanceof SecurityUser currentUser) {
                String headerValue = request.getHeader(WORKSPACE_HEADER);

                if (headerValue == null || headerValue.isBlank()) {
                    throw new BadRequestException(
                            ErrorCode.WORKSPACE_HEADER_MISSING,
                            "Header " + WORKSPACE_HEADER + " is missing on path: " + request.getRequestURI()
                    );
                }

                Long workspaceId;
                try {
                    workspaceId = Long.parseLong(headerValue.trim());
                } catch (NumberFormatException ex) {
                    throw new BadRequestException(
                            ErrorCode.WORKSPACE_HEADER_INVALID,
                            "Invalid numeric value for header " + WORKSPACE_HEADER + ": " + headerValue
                    );
                }

                // Загружаем актуальное членство и роль пользователя из БД,
                // чтобы изменения прав учитывались без перевыпуска JWT.
                Optional<WorkspaceMemberEntity> memberOpt = workspaceMemberRepository
                        .findByWorkspaceIdAndUserId(workspaceId, currentUser.getId());

                if (memberOpt.isEmpty()) {
                    throw new AccessDeniedException(
                            ErrorCode.NOT_A_WORKSPACE_MEMBER,
                            "User id=" + currentUser.getId() + " is not a member of workspace id=" + workspaceId
                    );
                }

                // Контекст пространства доступен сервисам на протяжении запроса,
                // поэтому его не нужно передавать через параметры каждого метода.
                WorkspaceMemberEntity member = memberOpt.get();
                WorkspaceContextHolder.setContext(new WorkspaceContext(workspaceId, member.getRole(), member.getWorkspace().isPersonal()));
            }

            filterChain.doFilter(request, response);

        // TODO: Ограничить область перехвата исключений логикой фильтра и предусмотреть случай, когда resolver не обработал исключение.
        } catch (Exception ex) {
            // Фильтр выполняется вне Spring MVC, поэтому передаём
            // исключение глобальному механизму обработки ошибок вручную.
            resolver.resolveException(request, response, null, ex);
        } finally {
            // Поток может быть переиспользован для другого запроса.
            WorkspaceContextHolder.clear();
        }
    }
}