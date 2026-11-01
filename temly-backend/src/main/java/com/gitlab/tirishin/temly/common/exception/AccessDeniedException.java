package com.gitlab.tirishin.temly.common.exception;

import lombok.Getter;

@Getter
public class AccessDeniedException extends RuntimeException {
    private final String errorCode;

    public AccessDeniedException(String errorCode) {
        super(errorCode);
        this.errorCode = errorCode;
    }

    public AccessDeniedException(String errorCode, String logDetails) {
        super(logDetails);
        this.errorCode = errorCode;
    }
}
