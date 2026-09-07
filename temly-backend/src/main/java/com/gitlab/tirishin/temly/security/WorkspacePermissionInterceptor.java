package com.gitlab.tirishin.temly.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class WorkspacePermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler
    ) {
        if (handler instanceof HandlerMethod handlerMethod) {
            // Ищем аннотацию сначала на самом методе, затем на контроллере
            RequirePermission annotation = handlerMethod.getMethodAnnotation(RequirePermission.class);

            if (annotation == null) {
                annotation = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
            }

            if (annotation != null) {
                WorkspaceContextHolder.requirePermission(annotation.value());
            }
        }
        return true;
    }
}