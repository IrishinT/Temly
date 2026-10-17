package com.gitlab.tirishin.temly.models.user.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Имя или фамилия: буквы любого алфавита, пробел, дефис, апостроф и точка, длина от 2 до 100.
 */
@Documented
@Constraint(validatedBy = PersonNameValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface PersonName {

    String message() default "Name contains invalid characters or has invalid length";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
