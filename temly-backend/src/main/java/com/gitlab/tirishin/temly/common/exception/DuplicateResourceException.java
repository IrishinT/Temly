package com.gitlab.tirishin.temly.common.exception;

import lombok.Getter;

@Getter
public class DuplicateResourceException extends RuntimeException{
    private final String errorCode;

    public DuplicateResourceException(String errorCode) {
        super(errorCode);
        this.errorCode = errorCode;
    }

    public DuplicateResourceException(String errorCode, String logDetails) {
        super(logDetails);
        this.errorCode = errorCode;
    }
}
