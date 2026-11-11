package com.gitlab.tirishin.temly.workspace.entity;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Поддерживаемые страны пространства. В БД хранится код страны, правило задаёт формат налогового номера.
 * Чтобы добавить страну, нужно добавить константу здесь и строку в списке стран на фронте.
 */
public enum CompanyCountry {

    RU("^(\\d{10}|\\d{12})$"),        // ИНН: 10 цифр для юрлиц, 12 для ИП и физлиц
    BY("^\\d{9}$"),                   // УНП: 9 цифр
    KZ("^\\d{12}$"),                  // БИН или ИИН: 12 цифр
    UA("^(\\d{8}|\\d{10})$"),         // ЕДРПОУ: 8 цифр для юрлиц, РНОКПП: 10 цифр для физлиц
    US("^\\d{2}-\\d{7}$"),            // EIN: XX-XXXXXXX
    DE("^DE\\d{9}$"),                 // USt-IdNr: DE и 9 цифр
    GB("^(GB)?(\\d{9}|\\d{12})$");    // VAT: 9 или 12 цифр, префикс GB необязателен

    private final Pattern taxIdPattern;

    CompanyCountry(String taxIdRegex) {
        this.taxIdPattern = Pattern.compile(taxIdRegex);
    }

    public boolean isValidTaxId(String taxId) {
        return taxIdPattern.matcher(taxId).matches();
    }

    public static Optional<CompanyCountry> fromCode(String code) {
        return Arrays.stream(values())
                .filter(country -> country.name().equals(code))
                .findFirst();
    }
}
