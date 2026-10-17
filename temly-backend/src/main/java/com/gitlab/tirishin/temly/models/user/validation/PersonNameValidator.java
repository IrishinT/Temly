package com.gitlab.tirishin.temly.models.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PersonNameValidator implements ConstraintValidator<PersonName, String> {

    private static final int MIN_LENGTH = 2;
    private static final int MAX_LENGTH = 100;

    // Первый символ - буква, дальше буквы, пробел, дефис, апостроф (обычный и typographic) и точка
    private static final Pattern ALLOWED = Pattern.compile("^[\\p{L}\\p{M}][\\p{L}\\p{M} .'\\u2019-]*$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Пустое значение проверяет @NotBlank
        if (value == null || value.isBlank()) {
            return true;
        }

        String name = value.trim().replaceAll("\\s+", " ");
        return name.length() >= MIN_LENGTH
                && name.length() <= MAX_LENGTH
                && ALLOWED.matcher(name).matches();
    }
}
