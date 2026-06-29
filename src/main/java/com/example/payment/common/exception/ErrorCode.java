package com.example.payment.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Centralized error codes so the API returns consistent, machine-readable errors.
 */
@Getter
public enum ErrorCode {

    // Generic
    VALIDATION_ERROR("VALIDATION_ERROR", HttpStatus.BAD_REQUEST),
    BAD_REQUEST("BAD_REQUEST", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("UNAUTHORIZED", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("FORBIDDEN", HttpStatus.FORBIDDEN),
    NOT_FOUND("NOT_FOUND", HttpStatus.NOT_FOUND),
    CONFLICT("CONFLICT", HttpStatus.CONFLICT),
    INTERNAL_ERROR("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR),

    // Auth
    EMAIL_ALREADY_EXISTS("EMAIL_ALREADY_EXISTS", HttpStatus.CONFLICT),
    INVALID_CREDENTIALS("INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED),
    INVALID_TOKEN("INVALID_TOKEN", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED("TOKEN_EXPIRED", HttpStatus.UNAUTHORIZED),

    // User
    USER_NOT_FOUND("USER_NOT_FOUND", HttpStatus.NOT_FOUND),

    // Wallet
    WALLET_NOT_FOUND("WALLET_NOT_FOUND", HttpStatus.NOT_FOUND),
    INSUFFICIENT_BALANCE("INSUFFICIENT_BALANCE", HttpStatus.UNPROCESSABLE_ENTITY),
    INVALID_AMOUNT("INVALID_AMOUNT", HttpStatus.BAD_REQUEST),
    WALLET_INACTIVE("WALLET_INACTIVE", HttpStatus.UNPROCESSABLE_ENTITY),

    // Transfer
    SELF_TRANSFER_NOT_ALLOWED("SELF_TRANSFER_NOT_ALLOWED", HttpStatus.BAD_REQUEST),

    // Payment
    PAYMENT_NOT_FOUND("PAYMENT_NOT_FOUND", HttpStatus.NOT_FOUND),
    PAYMENT_INVALID_STATE("PAYMENT_INVALID_STATE", HttpStatus.UNPROCESSABLE_ENTITY),
    MERCHANT_NOT_FOUND("MERCHANT_NOT_FOUND", HttpStatus.NOT_FOUND),

    // Refund
    REFUND_AMOUNT_EXCEEDED("REFUND_AMOUNT_EXCEEDED", HttpStatus.UNPROCESSABLE_ENTITY),
    REFUND_NOT_ALLOWED("REFUND_NOT_ALLOWED", HttpStatus.UNPROCESSABLE_ENTITY),

    // Idempotency
    IDEMPOTENCY_KEY_REQUIRED("IDEMPOTENCY_KEY_REQUIRED", HttpStatus.BAD_REQUEST),
    IDEMPOTENCY_CONFLICT("IDEMPOTENCY_CONFLICT", HttpStatus.CONFLICT);

    private final String code;
    private final HttpStatus status;

    ErrorCode(String code, HttpStatus status) {
        this.code = code;
        this.status = status;
    }
}
