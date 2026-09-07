package com.gitlab.tirishin.temly.security;

import com.gitlab.tirishin.temly.entities.WorkspacePermission;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    WorkspacePermission value();
}