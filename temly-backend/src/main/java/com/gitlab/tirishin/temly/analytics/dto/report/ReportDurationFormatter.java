package com.gitlab.tirishin.temly.analytics.dto.report;

public enum ReportDurationFormatter {

    // Часы и минуты, например 8:05
    HOURS_MINUTES("H:mm"),

    // Часы, минуты и секунды, например 8:05:09
    HOURS_MINUTES_SECONDS("H:mm:ss"),

    // Часы и минуты с ведущими нулями, например 08:05
    PADDED_HOURS_MINUTES("[HH]:mm"),

    // Часы, минуты и секунды с ведущими нулями, например 08:05:09
    PADDED_HOURS_MINUTES_SECONDS("[HH]:mm:ss");

    private final String excelFormat;

    ReportDurationFormatter(String excelFormat) {
        this.excelFormat = excelFormat;
    }

    public String getExcelFormat() {
        return excelFormat;
    }
}
