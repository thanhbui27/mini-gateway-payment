package com.example.payment.audit.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.entity.AuditLog;
import com.example.payment.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Records audit log entries for important actions. Writes run in their own
 * transaction so an audit failure never rolls back the business operation.
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long actorUserId, AuditAction action, String targetType, String targetId, String metadata) {
        AuditLog entry = AuditLog.builder()
                .actorUserId(actorUserId)
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .metadata(metadata)
                .ipAddress(resolveIp())
                .build();
        auditLogRepository.save(entry);
    }

    private String resolveIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> findAll(AuditAction action, Pageable pageable) {
        if (action != null) {
            return auditLogRepository.findByAction(action, pageable);
        }
        return auditLogRepository.findAll(pageable);
    }
}
