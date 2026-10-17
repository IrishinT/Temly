package com.gitlab.tirishin.temly.models.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;
import java.util.regex.Pattern;

public class StrictEmailValidator implements ConstraintValidator<StrictEmail, String> {

    private static final int MAX_LENGTH = 254;

    // Локальная часть до 64 символов, домен из меток ASCII, TLD от двух букв
    private static final Pattern PATTERN = Pattern.compile(
            "^[a-z0-9](?:[a-z0-9._%+-]{0,62}[a-z0-9])?"
                    + "@(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$"
    );

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Пустое значение проверяет @NotBlank
        if (value == null || value.isBlank()) {
            return true;
        }

        // Сравниваем в том же виде, в котором email сохраняется
        String email = value.trim().toLowerCase(Locale.ROOT);
        return email.length() <= MAX_LENGTH && PATTERN.matcher(email).matches();
    }
}
