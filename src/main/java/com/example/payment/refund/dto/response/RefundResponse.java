package com.example.payment.refund.dto.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record RefundResponse(
        Long id,
        String refundCode,
        Long paymentId,
        String paymentCode,
        BigDecimal amount,
        BigDecimal totalRefundedAmount,
        String paymentStatus,
        String reason,
        Instant createdAt
) {
}
