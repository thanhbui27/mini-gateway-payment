package com.example.payment.merchant.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record MerchantResponse(
        Long id,
        Long userId,
        String businessName,
        String apiKey,
        String defaultCallbackUrl,
        boolean active,
        Instant createdAt
) {
}
