package com.gitlab.tirishin.temly.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PasswordComplexityValidator implements ConstraintValidator<PasswordComplexity, String> {

    private static final int MIN_LENGTH = 8;
    private static final int MIN_SCORE = 2;

    // Строчные и прописные буквы любого мирового языка (Unicode Lowercase / Uppercase)
    private static final Pattern HAS_LOWER = Pattern.compile("\\p{Ll}");
    private static final Pattern HAS_UPPER = Pattern.compile("\\p{Lu}");

    // Цифры (\p{Nd}), знаки препинания (\p{P}), математические/денежные символы (\p{S})
    // и алфавитные символы без регистра (\p{Lo} - китайский, японский, арабский, иврит и др.)
    private static final Pattern HAS_DIGIT_OR_SPECIAL_OR_UNICODE =
            Pattern.compile("[\\p{Nd}\\p{P}\\p{S}\\p{Lo}]");

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null || password.isBlank()) {
            return true; // проверяется @NotBlank
        }

        int score = 0;

        // Длина >= 8
        if (password.length() >= MIN_LENGTH) {
            score++;
        }

        // Разный регистр (работает для европейских языков, кириллицы и т.д.)
        if (HAS_LOWER.matcher(password).find() && HAS_UPPER.matcher(password).find()) {
            score++;
        }

        // Цифры, спецсимволы, эмодзи или иероглифы/не-регистровые алфавиты
        if (HAS_DIGIT_OR_SPECIAL_OR_UNICODE.matcher(password).find()) {
            score++;
        }

        return score >= MIN_SCORE;
    }
}