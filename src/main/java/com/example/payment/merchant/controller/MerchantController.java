package com.example.payment.merchant.controller;

import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.merchant.dto.request.CreateMerchantRequest;
import com.example.payment.merchant.dto.response.MerchantResponse;
import com.example.payment.merchant.mapper.MerchantMapper;
import com.example.payment.merchant.service.MerchantService;
import com.example.payment.payment.dto.request.CreatePaymentRequest;
import com.example.payment.payment.dto.response.PaymentResponse;
import com.example.payment.payment.mapper.PaymentMapper;
import com.example.payment.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/merchant")
@RequiredArgsConstructor
@Tag(name = "Merchant", description = "Merchant profile and payment creation")
public class MerchantController {

    private final MerchantService merchantService;
    private final MerchantMapper merchantMapper;
    private final PaymentService paymentService;
    private final PaymentMapper paymentMapper;

    @PostMapping("/profile")
    @Operation(summary = "Create or fetch the current merchant's profile")
    public ResponseEntity<ApiResponse<MerchantResponse>> createProfile(
            @Valid @RequestBody CreateMerchantRequest request) {
        var merchant = merchantService.createForUser(SecurityUtils.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(merchantMapper.toResponse(merchant), "Merchant profile ready"));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get the current merchant's profile")
    public ResponseEntity<ApiResponse<MerchantResponse>> getProfile() {
        var merchant = merchantService.getByUserId(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success(merchantMapper.toResponse(merchant)));
    }

    @PostMapping("/payments")
    @Operation(summary = "Create a payment request for an order")
    public ResponseEntity<ApiResponse<PaymentResponse>> createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {
        var payment = paymentService.createPayment(SecurityUtils.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(paymentMapper.toResponse(payment), "Payment created"));
    }
}
