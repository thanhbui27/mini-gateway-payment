package com.example.payment.admin.controller;

import com.example.payment.admin.dto.response.AdminOverviewResponse;
import com.example.payment.admin.service.AdminService;
import com.example.payment.audit.dto.response.AuditLogResponse;
import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.mapper.AuditLogMapper;
import com.example.payment.audit.service.AuditService;
import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.response.PageResponse;
import com.example.payment.payment.dto.response.PaymentResponse;
import com.example.payment.payment.mapper.PaymentMapper;
import com.example.payment.payment.repository.PaymentRepository;
import com.example.payment.transaction.dto.response.TransactionResponse;
import com.example.payment.transaction.mapper.TransactionMapper;
import com.example.payment.transaction.service.TransactionService;
import com.example.payment.user.dto.response.UserResponse;
import com.example.payment.user.mapper.UserMapper;
import com.example.payment.user.service.UserService;
import com.example.payment.webhook.dto.response.WebhookEventResponse;
import com.example.payment.webhook.mapper.WebhookEventMapper;
import com.example.payment.webhook.repository.WebhookEventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Administrative dashboards and listings (ADMIN only)")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final UserMapper userMapper;
    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;
    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final WebhookEventRepository webhookEventRepository;
    private final WebhookEventMapper webhookEventMapper;
    private final AuditService auditService;
    private final AuditLogMapper auditLogMapper;

    @GetMapping("/overview")
    @Operation(summary = "System-wide statistics")
    public ResponseEntity<ApiResponse<AdminOverviewResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.success(adminService.overview()));
    }

    @GetMapping("/users")
    @Operation(summary = "List all users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(userService.findAll(pageable), userMapper::toResponse)));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all transactions")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> transactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(transactionService.findAll(pageable), transactionMapper::toResponse)));
    }

    @GetMapping("/payments")
    @Operation(summary = "List all payments")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> payments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(paymentRepository.findAll(pageable), paymentMapper::toResponse)));
    }

    @GetMapping("/webhooks")
    @Operation(summary = "List all webhook events")
    public ResponseEntity<ApiResponse<PageResponse<WebhookEventResponse>>> webhooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(webhookEventRepository.findAllByOrderByCreatedAtDesc(pageable),
                        webhookEventMapper::toResponse)));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "List audit logs, optionally filtered by action")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> auditLogs(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(auditService.findAll(action, pageable), auditLogMapper::toResponse)));
    }
}
