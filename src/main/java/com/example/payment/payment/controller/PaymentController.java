package com.example.payment.payment.controller;

import com.example.payment.common.idempotency.IdempotencyService;
import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.payment.dto.response.PaymentResponse;
import com.example.payment.payment.mapper.PaymentMapper;
import com.example.payment.payment.service.PaymentService;
import com.example.payment.refund.dto.request.RefundRequest;
import com.example.payment.refund.dto.response.RefundResponse;
import com.example.payment.refund.service.RefundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payment", description = "View, pay, cancel and refund payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentMapper paymentMapper;
    private final RefundService refundService;
    private final IdempotencyService idempotencyService;

    @GetMapping("/{paymentCode}")
    @Operation(summary = "Get a payment by its code")
    public ResponseEntity<ApiResponse<PaymentResponse>> get(@PathVariable String paymentCode) {
        var payment = paymentService.getByCode(paymentCode);
        return ResponseEntity.ok(ApiResponse.success(paymentMapper.toResponse(payment)));
    }

    @PostMapping("/{paymentCode}/pay")
    @Operation(summary = "Pay a pending payment using the current user's wallet (idempotent)")
    public ResponseEntity<ApiResponse<PaymentResponse>> pay(
            @PathVariable String paymentCode,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {

        Long userId = SecurityUtils.currentUserId();
        var result = idempotencyService.execute(userId, idempotencyKey,
                "POST /api/payments/" + paymentCode + "/pay",
                paymentCode, PaymentResponse.class,
                () -> paymentMapper.toResponse(paymentService.pay(paymentCode, userId)));

        return ResponseEntity.ok(ApiResponse.success(result.value(),
                result.replayed() ? "Replayed (idempotent)" : "Payment processed"));
    }

    @PostMapping("/{paymentCode}/cancel")
    @Operation(summary = "Cancel a pending payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> cancel(@PathVariable String paymentCode) {
        var payment = paymentService.cancel(paymentCode, SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success(paymentMapper.toResponse(payment), "Payment cancelled"));
    }

    @PostMapping("/{paymentCode}/refund")
    @PreAuthorize("hasAnyRole('MERCHANT', 'ADMIN')")
    @Operation(summary = "Refund a payment fully or partially (merchant/admin, idempotent)")
    public ResponseEntity<ApiResponse<RefundResponse>> refund(
            @PathVariable String paymentCode,
            @Valid @RequestBody RefundRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {

        Long userId = SecurityUtils.currentUserId();
        var result = idempotencyService.execute(userId, idempotencyKey,
                "POST /api/payments/" + paymentCode + "/refund",
                request, RefundResponse.class,
                () -> refundService.refund(paymentCode, request.amount(), request.reason(), userId));

        return ResponseEntity.ok(ApiResponse.success(result.value(),
                result.replayed() ? "Replayed (idempotent)" : "Refund processed"));
    }
}
