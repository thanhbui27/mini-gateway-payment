package com.example.payment.transaction.dto.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record TransactionResponse(
        Long id,
        String transactionCode,
        String type,
        BigDecimal amount,
        String currency,
        String status,
        Long initiatorUserId,
        Long counterpartyUserId,
        Long paymentId,
        String description,
        Instant createdAt
) {
}
