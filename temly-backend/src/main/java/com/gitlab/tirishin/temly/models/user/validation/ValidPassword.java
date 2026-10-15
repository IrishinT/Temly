package com.gitlab.tirishin.temly.models.user.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Пароль не длиннее 40 символов и не длиннее 72 байт в UTF-8 (лимит BCrypt).
 * Минимальную длину проверяет отдельная аннотация @Size.
 */
@Documented
@Constraint(validatedBy = PasswordLengthValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default "Password is too long";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
