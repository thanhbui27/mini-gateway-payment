package com.example.payment.webhook.service;

import com.example.payment.webhook.config.WebhookProperties;
import com.example.payment.webhook.entity.WebhookEvent;
import com.example.payment.webhook.entity.WebhookStatus;
import com.example.payment.webhook.repository.WebhookEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Periodically re-delivers webhook events that are still pending and due for
 * retry. Runs every minute.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookRetryScheduler {

    private final WebhookEventRepository webhookEventRepository;
    private final WebhookService webhookService;
    private final WebhookProperties properties;

    @Scheduled(fixedDelayString = "${app.webhook.retry-interval-ms:60000}")
    public void retryPendingWebhooks() {
        List<WebhookEvent> due = webhookEventRepository.findDueForRetry(
                WebhookStatus.PENDING, properties.getMaxRetries(), Instant.now(),
                PageRequest.of(0, 50));

        if (due.isEmpty()) {
            return;
        }
        log.debug("Retrying {} pending webhook(s)", due.size());
        for (WebhookEvent event : due) {
            webhookService.deliver(event.getId());
        }
    }
}
