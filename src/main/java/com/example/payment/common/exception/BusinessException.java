package com.example.payment.common.exception;

import lombok.Getter;

/**
 * Base exception for all expected business-rule violations. Carries an
 * {@link ErrorCode} so the global handler can map it to a proper HTTP status.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getCode());
        this.errorCode = errorCode;
    }
}
