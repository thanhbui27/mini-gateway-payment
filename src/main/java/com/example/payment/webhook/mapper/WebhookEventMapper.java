package com.example.payment.webhook.mapper;

import com.example.payment.webhook.dto.response.WebhookEventResponse;
import com.example.payment.webhook.entity.WebhookEvent;
import org.springframework.stereotype.Component;

@Component
public class WebhookEventMapper {

    public WebhookEventResponse toResponse(WebhookEvent event) {
        return WebhookEventResponse.builder()
                .id(event.getId())
                .paymentId(event.getPaymentId())
                .eventType(event.getEventType().name())
                .callbackUrl(event.getCallbackUrl())
                .status(event.getStatus().name())
                .retryCount(event.getRetryCount())
                .nextRetryAt(event.getNextRetryAt())
                .lastError(event.getLastError())
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }
}
