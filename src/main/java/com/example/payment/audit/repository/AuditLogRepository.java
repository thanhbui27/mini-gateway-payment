package com.example.payment.audit.repository;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByAction(AuditAction action, Pageable pageable);

    Page<AuditLog> findByActorUserId(Long actorUserId, Pageable pageable);
}
