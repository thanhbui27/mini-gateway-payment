package com.example.payment.audit.mapper;

import com.example.payment.audit.dto.response.AuditLogResponse;
import com.example.payment.audit.entity.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    public AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .actorUserId(log.getActorUserId())
                .action(log.getAction().name())
                .targetType(log.getTargetType())
                .targetId(log.getTargetId())
                .metadata(log.getMetadata())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
