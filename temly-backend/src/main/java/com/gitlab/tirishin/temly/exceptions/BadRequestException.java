package com.gitlab.tirishin.temly.exceptions;

import lombok.Getter;

@Getter
public class BadRequestException extends RuntimeException {
    private final String errorCode;

    public BadRequestException(String errorCode) {
        super(errorCode);
        this.errorCode = errorCode;
    }

    public BadRequestException(String errorCode, String logDetails) {
        super(logDetails);
        this.errorCode = errorCode;
    }
}
