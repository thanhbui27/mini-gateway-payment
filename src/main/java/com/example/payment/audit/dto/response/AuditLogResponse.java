package com.example.payment.audit.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String action,
        String targetType,
        String targetId,
        String metadata,
        String ipAddress,
        Instant createdAt
) {
}
