package com.example.payment.wallet.dto.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Builder
public record WalletResponse(
        Long id,
        Long userId,
        BigDecimal availableBalance,
        BigDecimal pendingBalance,
        BigDecimal frozenBalance,
        String currency,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}
