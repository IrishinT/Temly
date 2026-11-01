package com.gitlab.tirishin.temly.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors,
        Long retryAfterSeconds
) {
    public static ErrorResponse of(int status, String code, String error, String message, String path) {
        return new ErrorResponse(Instant.now(), status, code, error, message, path, null, null);
    }

    public static ErrorResponse ofRateLimit(int status, String code, String error, String message, String path, long retryAfterSeconds) {
        return new ErrorResponse(Instant.now(), status, code, error, message, path, null, retryAfterSeconds);
    }

    public static ErrorResponse ofValidation(int status, String code, String error, String message, String path, Map<String, String> validationErrors) {
        return new ErrorResponse(Instant.now(), status, code, error, message, path, validationErrors, null);
    }
}