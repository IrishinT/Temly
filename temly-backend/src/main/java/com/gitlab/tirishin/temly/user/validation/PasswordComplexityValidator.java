package com.gitlab.tirishin.temly.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PasswordComplexityValidator implements ConstraintValidator<PasswordComplexity, String> {

    private static final int MIN_DIVERSITY_SCORE = 2;

    // Любая буква любого мирового алфавита
    private static final Pattern HAS_LETTER = Pattern.compile("\\p{L}");

    // Строчные и заглавные буквы для алфавитов с регистром
    private static final Pattern HAS_LOWER = Pattern.compile("\\p{Ll}");
    private static final Pattern HAS_UPPER = Pattern.compile("\\p{Lu}");

    // Алфавиты без регистра (китайские иероглифы, арабский, иврит и т.д.)
    private static final Pattern HAS_UNCASED_LETTER = Pattern.compile("\\p{Lo}");

    // Десятичные цифры
    private static final Pattern HAS_DIGIT = Pattern.compile("\\p{Nd}");

    // Специальные символы, валюты, знаки препинания, эмодзи
    private static final Pattern HAS_SPECIAL = Pattern.compile("[\\p{P}\\p{S}]");

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null || password.isBlank()) {
            return true;
        }

        // В пароле должна быть хотя бы одна буква
        if (!HAS_LETTER.matcher(password).find()) {
            return false;
        }

        int diversityScore = 0;

        // Регистр (строчная + заглавная) ИЛИ символы без регистра (иероглифы)
        boolean hasCasedPair = HAS_LOWER.matcher(password).find() && HAS_UPPER.matcher(password).find();
        boolean hasUncased = HAS_UNCASED_LETTER.matcher(password).find();
        if (hasCasedPair || hasUncased) {
            diversityScore++;
        }

        if (HAS_DIGIT.matcher(password).find()) {
            diversityScore++;
        }

        // Есть спецсимволы
        if (HAS_SPECIAL.matcher(password).find()) {
            diversityScore++;
        }

        return diversityScore >= MIN_DIVERSITY_SCORE;
    }
}