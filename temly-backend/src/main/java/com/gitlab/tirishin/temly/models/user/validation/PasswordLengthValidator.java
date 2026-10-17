package com.gitlab.tirishin.temly.models.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class PasswordLengthValidator implements ConstraintValidator<ValidPassword, String> {

    private static final int MAX_CHARS = 40;
    // BCrypt использует только первые 72 байта пароля
    private static final int MAX_BYTES = 72;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Пустое значение проверяет @NotBlank
        if (value == null) {
            return true;
        }

        if (value.codePointCount(0, value.length()) > MAX_CHARS) {
            return false;
        }
        return value.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
