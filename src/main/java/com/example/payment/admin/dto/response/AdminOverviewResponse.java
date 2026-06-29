package com.example.payment.admin.dto.response;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record AdminOverviewResponse(
        long totalUsers,
        long totalWallets,
        BigDecimal totalPaymentVolume,
        long totalSuccessfulPayments,
        long totalFailedPayments,
        BigDecimal totalRefundAmount,
        long pendingWebhookCount
) {
}
