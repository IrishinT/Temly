package com.gitlab.tirishin.temly.exceptions;

import lombok.Getter;

@Getter
public class RateLimitException extends RuntimeException {
    private final String errorCode;
    private final long retryAfterSeconds;

    public RateLimitException(String errorCode, long retryAfterSeconds, String message) {
        super(message);
        this.errorCode = errorCode;
        this.retryAfterSeconds = retryAfterSeconds;
    }
}