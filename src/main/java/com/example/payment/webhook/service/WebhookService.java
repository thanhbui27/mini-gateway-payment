package com.example.payment.webhook.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.payment.entity.Payment;
import com.example.payment.webhook.config.WebhookProperties;
import com.example.payment.webhook.entity.WebhookEvent;
import com.example.payment.webhook.entity.WebhookEventType;
import com.example.payment.webhook.entity.WebhookStatus;
import com.example.payment.webhook.repository.WebhookEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates and delivers merchant webhook callbacks. Delivery uses a simple
 * exponential backoff and is capped at {@code maxRetries} attempts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final WebhookEventRepository webhookEventRepository;
    private final WebhookProperties properties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    /**
     * Creates a PENDING webhook event for a payment. If the payment has no
     * callback URL, no event is created.
     */
    @Transactional
    public WebhookEvent createEvent(Payment payment, WebhookEventType eventType) {
        if (payment.getCallbackUrl() == null || payment.getCallbackUrl().isBlank()) {
            return null;
        }
        WebhookEvent event = WebhookEvent.builder()
                .paymentId(payment.getId())
                .eventType(eventType)
                .callbackUrl(payment.getCallbackUrl())
                .payload(buildPayload(payment, eventType))
                .status(WebhookStatus.PENDING)
                .retryCount(0)
                .nextRetryAt(Instant.now())
                .build();
        return webhookEventRepository.save(event);
    }

    private String buildPayload(Payment payment, WebhookEventType eventType) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventType", eventType.name());
        payload.put("paymentCode", payment.getPaymentCode());
        payload.put("orderId", payment.getOrderId());
        payload.put("amount", payment.getAmount());
        payload.put("refundedAmount", payment.getRefundedAmount());
        payload.put("currency", payment.getCurrency());
        payload.put("status", payment.getStatus().name());
        payload.put("timestamp", Instant.now().toString());
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            return "{}";
        }
    }

    /**
     * Attempts to deliver one webhook event. Each attempt runs in its own
     * transaction so one failing delivery never blocks others.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Long eventId) {
        WebhookEvent event = webhookEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() == WebhookStatus.SUCCESS) {
            return;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.add("X-Webhook-Event", event.getEventType().name());
            HttpEntity<String> request = new HttpEntity<>(event.getPayload(), headers);

            ResponseEntity<String> response =
                    restTemplate.postForEntity(event.getCallbackUrl(), request, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                event.setStatus(WebhookStatus.SUCCESS);
                event.setLastError(null);
                event.setNextRetryAt(null);
                webhookEventRepository.save(event);
                auditService.log(null, AuditAction.WEBHOOK_SENT, "WEBHOOK", String.valueOf(event.getId()),
                        "attempt=" + (event.getRetryCount() + 1));
            } else {
                markFailure(event, "HTTP " + response.getStatusCode().value());
            }
        } catch (Exception ex) {
            markFailure(event, ex.getMessage());
        }
    }

    /**
     * Records a failed attempt: increments retryCount and schedules the next
     * retry using exponential backoff (base * 2^retryCount). Once the retry cap
     * is reached the event is marked FAILED permanently.
     */
    private void markFailure(WebhookEvent event, String error) {
        int attempts = event.getRetryCount() + 1;
        event.setRetryCount(attempts);
        event.setLastError(error != null && error.length() > 500 ? error.substring(0, 500) : error);

        if (attempts >= properties.getMaxRetries()) {
            event.setStatus(WebhookStatus.FAILED);
            event.setNextRetryAt(null);
            auditService.log(null, AuditAction.WEBHOOK_FAILED, "WEBHOOK", String.valueOf(event.getId()),
                    "exhausted retries=" + attempts);
        } else {
            event.setStatus(WebhookStatus.PENDING);
            long backoff = properties.getBaseBackoffSeconds() * (1L << attempts);
            event.setNextRetryAt(Instant.now().plus(backoff, ChronoUnit.SECONDS));
        }
        webhookEventRepository.save(event);
    }
}
