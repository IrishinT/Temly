package com.gitlab.tirishin.temly.common.exception;

import lombok.Getter;

@Getter
public class ResourceNotFoundException extends RuntimeException {

    private final String errorCode;

    public ResourceNotFoundException(String errorCode) {
        super(errorCode);
        this.errorCode = errorCode;
    }

    public ResourceNotFoundException(String errorCode, String logDetails) {
        super(logDetails);
        this.errorCode = errorCode;
    }
}
