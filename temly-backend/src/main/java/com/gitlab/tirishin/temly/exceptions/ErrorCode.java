package com.gitlab.tirishin.temly.exceptions;


public class ErrorCode {

    // Запрещено создавать экземпляры данного класса
    private ErrorCode() {}

    // --- Общие ---
    public static final String INTERNAL_SERVER_ERROR = "INTERNAL_SERVER_ERROR";
    public static final String BAD_CREDENTIALS = "BAD_CREDENTIALS";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String JWT_INVALID = "JWT_INVALID";

    // --- Пользователи и Авторизация ---
    public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    public static final String USER_ALREADY_EXISTS = "USER_ALREADY_EXISTS";

    // --- Проекты ---
    public static final String PROJECT_NOT_FOUND = "PROJECT_NOT_FOUND";
    public static final String PROJECT_NAME_TAKEN = "PROJECT_NAME_TAKEN";

    // --- Таймер ---
    public static final String TIMER_NO_ACTIVE = "TIMER_NO_ACTIVE";
    public static final String TIMER_ALREADY_RUNNING = "TIMER_ALREADY_RUNNING";
    public static final String INVALID_TIME_RANGE = "INVALID_TIME_RANGE";
    public static final String TIME_ENTRY_NOT_FOUND = "TIME_ENTRY_NOT_FOUND";

}
