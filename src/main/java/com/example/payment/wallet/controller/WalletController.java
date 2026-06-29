package com.example.payment.wallet.controller;

import com.example.payment.common.idempotency.IdempotencyService;
import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.transaction.dto.response.TransactionResponse;
import com.example.payment.transaction.mapper.TransactionMapper;
import com.example.payment.wallet.dto.request.AmountRequest;
import com.example.payment.wallet.dto.response.WalletResponse;
import com.example.payment.wallet.mapper.WalletMapper;
import com.example.payment.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallet", description = "Wallet balance, top-up and withdraw")
public class WalletController {

    private final WalletService walletService;
    private final WalletMapper walletMapper;
    private final TransactionMapper transactionMapper;
    private final IdempotencyService idempotencyService;

    @GetMapping("/me")
    @Operation(summary = "Get the current user's wallet")
    public ResponseEntity<ApiResponse<WalletResponse>> myWallet() {
        var wallet = walletService.getByUserId(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success(walletMapper.toResponse(wallet)));
    }

    @PostMapping("/top-up")
    @Operation(summary = "Add funds to the wallet (idempotent)")
    public ResponseEntity<ApiResponse<TransactionResponse>> topUp(
            @Valid @RequestBody AmountRequest request,
            @Parameter(description = "Idempotency key to safely retry") @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {

        Long userId = SecurityUtils.currentUserId();
        var result = idempotencyService.execute(userId, idempotencyKey, "POST /api/wallets/top-up",
                request, TransactionResponse.class,
                () -> transactionMapper.toResponse(walletService.topUp(userId, request.amount(), request.description())));

        return ResponseEntity.ok(ApiResponse.success(result.value(),
                result.replayed() ? "Replayed (idempotent)" : "Top-up successful"));
    }

    @PostMapping("/withdraw")
    @Operation(summary = "Withdraw funds from the wallet (idempotent)")
    public ResponseEntity<ApiResponse<TransactionResponse>> withdraw(
            @Valid @RequestBody AmountRequest request,
            @Parameter(description = "Idempotency key to safely retry") @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {

        Long userId = SecurityUtils.currentUserId();
        var result = idempotencyService.execute(userId, idempotencyKey, "POST /api/wallets/withdraw",
                request, TransactionResponse.class,
                () -> transactionMapper.toResponse(walletService.withdraw(userId, request.amount(), request.description())));

        return ResponseEntity.ok(ApiResponse.success(result.value(),
                result.replayed() ? "Replayed (idempotent)" : "Withdraw successful"));
    }
}
