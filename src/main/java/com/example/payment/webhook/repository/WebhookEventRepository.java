package com.example.payment.webhook.repository;

import com.example.payment.webhook.entity.WebhookEvent;
import com.example.payment.webhook.entity.WebhookStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    /**
     * Finds webhook events that are due for delivery/retry: still PENDING,
     * under the retry cap, and whose nextRetryAt has elapsed.
     */
    @Query("select w from WebhookEvent w where w.status = :status " +
            "and w.retryCount < :maxRetries " +
            "and (w.nextRetryAt is null or w.nextRetryAt <= :now) " +
            "order by w.createdAt asc")
    List<WebhookEvent> findDueForRetry(@Param("status") WebhookStatus status,
                                       @Param("maxRetries") int maxRetries,
                                       @Param("now") Instant now,
                                       Pageable pageable);

    long countByStatus(WebhookStatus status);

    Page<WebhookEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
