package com.gitlab.tirishin.temly.common.exception;

import lombok.Getter;

/**
 * Превышен лимит инстанса или функция отключена настройками application.limits.*
 */
@Getter
public class LimitExceededException extends RuntimeException {
    private final String errorCode;

    public LimitExceededException(String errorCode, String logDetails) {
        super(logDetails);
        this.errorCode = errorCode;
    }
}
