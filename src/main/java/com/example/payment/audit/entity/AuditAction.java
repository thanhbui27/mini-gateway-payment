package com.example.payment.audit.entity;

public enum AuditAction {
    REGISTER,
    LOGIN,
    TOP_UP,
    WITHDRAW,
    TRANSFER,
    CREATE_PAYMENT,
    PAY_PAYMENT,
    CANCEL_PAYMENT,
    REFUND,
    WEBHOOK_SENT,
    WEBHOOK_FAILED
}
