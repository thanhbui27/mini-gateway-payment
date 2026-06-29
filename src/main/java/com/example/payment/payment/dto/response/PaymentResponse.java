package com.example.payment.payment.dto.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record PaymentResponse(
        Long id,
        String paymentCode,
        Long merchantId,
        String orderId,
        BigDecimal amount,
        BigDecimal refundedAmount,
        String currency,
        String description,
        String status,
        String callbackUrl,
        Long payerUserId,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt
) {
}
