package com.example.payment.webhook.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record WebhookEventResponse(
        Long id,
        Long paymentId,
        String eventType,
        String callbackUrl,
        String status,
        int retryCount,
        Instant nextRetryAt,
        String lastError,
        Instant createdAt,
        Instant updatedAt
) {
}
