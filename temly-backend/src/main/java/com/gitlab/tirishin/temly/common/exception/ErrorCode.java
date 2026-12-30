package com.gitlab.tirishin.temly.common.exception;

public class ErrorCode {

    // Запрещено создавать экземпляры данного класса
    private ErrorCode() {}

    // --- Общие ---
    public static final String INTERNAL_SERVER_ERROR = "INTERNAL_SERVER_ERROR";
    public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";
    public static final String BAD_CREDENTIALS = "BAD_CREDENTIALS";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String INVALID_REQUEST_BODY = "INVALID_REQUEST_BODY";
    public static final String CLOSURE_REQUEST_IN_PROGRESS = "CLOSURE_REQUEST_IN_PROGRESS";
    public static final String INVALID_PARAMETER = "INVALID_PARAMETER";
    public static final String MISSING_PARAMETER = "MISSING_PARAMETER";
    public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
    public static final String INVALID_SORT = "INVALID_SORT";
    public static final String DATA_CONFLICT = "DATA_CONFLICT";
    public static final String JWT_INVALID = "JWT_INVALID";

    // --- Воркспейсы и Участники ---
    public static final String WORKSPACE_HEADER_MISSING = "WORKSPACE_HEADER_MISSING";
    public static final String WORKSPACE_HEADER_INVALID = "WORKSPACE_HEADER_INVALID";
    public static final String WORKSPACE_NOT_FOUND = "WORKSPACE_NOT_FOUND";
    public static final String NOT_A_WORKSPACE_MEMBER = "NOT_A_WORKSPACE_MEMBER";
    public static final String WORKSPACE_PERSONAL_DELETE_FORBIDDEN = "WORKSPACE_PERSONAL_DELETE_FORBIDDEN";
    public static final String MEMBER_ALREADY_EXISTS = "MEMBER_ALREADY_EXISTS";
    public static final String MEMBER_NOT_FOUND = "MEMBER_NOT_FOUND";
    public static final String CANNOT_REMOVE_OWNER = "CANNOT_REMOVE_OWNER";
    public static final String WORKSPACE_PERSONAL_EDIT_FORBIDDEN = "WORKSPACE_PERSONAL_EDIT_FORBIDDEN";
    public static final String WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN = "WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN";
    public static final String WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN = "WORKSPACE_PERSONAL_SETTINGS_FORBIDDEN";
    public static final String TAX_ID_INVALID = "TAX_ID_INVALID";
    public static final String COMPANY_COUNTRY_UNSUPPORTED = "COMPANY_COUNTRY_UNSUPPORTED";
    public static final String WORKSPACE_PROJECT_DELETE_PROHIBITED = "WORKSPACE_PROJECT_DELETE_PROHIBITED";
    public static final String WORKSPACE_CLIENT_DELETE_PROHIBITED = "WORKSPACE_CLIENT_DELETE_PROHIBITED";
    public static final String TIME_ENTRY_LOCKED = "TIME_ENTRY_LOCKED";
    public static final String TIME_ZONE_INVALID = "TIME_ZONE_INVALID";
    public static final String HOURLY_RATE_NOT_SET = "HOURLY_RATE_NOT_SET";
    public static final String INVOICE_CLIENT_REQUIRED = "INVOICE_CLIENT_REQUIRED";

    // --- Пользователи и Авторизация ---
    public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    public static final String USER_ALREADY_EXISTS = "USER_ALREADY_EXISTS";
    public static final String TOKEN_INVALID = "TOKEN_INVALID";
    public static final String TOKEN_EXPIRED = "TOKEN_EXPIRED";
    public static final String USER_NOT_VERIFIED = "USER_NOT_VERIFIED";
    public static final String PASSWORD_MISMATCH = "PASSWORD_MISMATCH";
    public static final String PASSWORD_SAME_AS_OLD = "PASSWORD_SAME_AS_OLD";

    // --- Проекты ---
    public static final String PROJECT_NOT_FOUND = "PROJECT_NOT_FOUND";
    public static final String PROJECT_NAME_TAKEN = "PROJECT_NAME_TAKEN";

    // --- Таймер ---
    public static final String TIMER_NO_ACTIVE = "TIMER_NO_ACTIVE";
    public static final String TIMER_ALREADY_RUNNING = "TIMER_ALREADY_RUNNING";
    public static final String INVALID_TIME_RANGE = "INVALID_TIME_RANGE";
    public static final String TIME_ENTRY_NOT_FOUND = "TIME_ENTRY_NOT_FOUND";

    public static final String CLIENT_NOT_FOUND = "CLIENT_NOT_FOUND";
    public static final String CLIENT_NAME_TAKEN = "CLIENT_NAME_TAKEN";
    public static final String CLIENT_NOT_ARCHIVED = "CLIENT_NOT_ARCHIVED";

    public static final String TAG_NOT_FOUND = "TAG_NOT_FOUND";
    public static final String TAG_NAME_TAKEN = "TAG_NAME_TAKEN";

    public static final String PROJECT_ARCHIVED = "PROJECT_ARCHIVED";
    public static final String CLIENT_ARCHIVED = "CLIENT_ARCHIVED";

    public static final String TOO_MANY_REQUESTS = "TOO_MANY_REQUESTS";
    public static final String TOO_MANY_LOGIN_ATTEMPTS = "TOO_MANY_LOGIN_ATTEMPTS";

    public static final String REGISTRATION_DISABLED = "REGISTRATION_DISABLED";
    public static final String REGISTRATION_DOMAIN_NOT_ALLOWED = "REGISTRATION_DOMAIN_NOT_ALLOWED";
    public static final String USER_LIMIT_REACHED = "USER_LIMIT_REACHED";
    public static final String WORKSPACE_LIMIT_REACHED = "WORKSPACE_LIMIT_REACHED";
    public static final String TEAM_WORKSPACE_LIMIT_REACHED = "TEAM_WORKSPACE_LIMIT_REACHED";
    public static final String MEMBER_LIMIT_REACHED = "MEMBER_LIMIT_REACHED";
    public static final String REPORT_RANGE_TOO_LARGE = "REPORT_RANGE_TOO_LARGE";
    public static final String REPORT_TOO_LARGE = "REPORT_TOO_LARGE";
    public static final String EXPORT_TOO_LARGE = "EXPORT_TOO_LARGE";
    public static final String BATCH_TOO_LARGE = "BATCH_TOO_LARGE";
    public static final String TOO_MANY_TAGS = "TOO_MANY_TAGS";
    public static final String TOO_LONG_DURATION = "TOO_LONG_DURATION";
    public static final String ENTRY_TOO_OLD = "ENTRY_TOO_OLD";
    public static final String ENTRY_START_SHIFT_TOO_LARGE = "ENTRY_START_SHIFT_TOO_LARGE";
    public static final String ENTRY_IN_FUTURE = "ENTRY_IN_FUTURE";
    public static final String ENTRY_LOCKED = "ENTRY_LOCKED";
    public static final String TAGS_LIMIT_REACHED = "TAGS_LIMIT_REACHED";
    public static final String PROJECTS_LIMIT_REACHED = "PROJECTS_LIMIT_REACHED";
    public static final String CLIENTS_LIMIT_REACHED = "CLIENTS_LIMIT_REACHED";
    public static final String DAILY_ENTRIES_LIMIT_REACHED = "DAILY_ENTRIES_LIMIT_REACHED";

    // --- Приглашения ---
    public static final String INVITATION_NOT_FOUND = "INVITATION_NOT_FOUND";
    public static final String INVITATION_EXPIRED = "INVITATION_EXPIRED";
    public static final String INVITATION_ALREADY_EXISTS = "INVITATION_ALREADY_EXISTS";
    public static final String INVITATION_EMAIL_MISMATCH = "INVITATION_EMAIL_MISMATCH";
    public static final String DAILY_INVITES_LIMIT_REACHED = "DAILY_INVITES_LIMIT_REACHED";

}
