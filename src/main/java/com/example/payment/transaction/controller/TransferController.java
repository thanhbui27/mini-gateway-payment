package com.example.payment.transaction.controller;

import com.example.payment.common.idempotency.IdempotencyService;
import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.transaction.dto.request.TransferRequest;
import com.example.payment.transaction.dto.response.TransactionResponse;
import com.example.payment.transaction.mapper.TransactionMapper;
import com.example.payment.transaction.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfer", description = "Peer-to-peer money transfers")
public class TransferController {

    private final TransferService transferService;
    private final TransactionMapper transactionMapper;
    private final IdempotencyService idempotencyService;

    @PostMapping
    @Operation(summary = "Transfer money to another user (idempotent)")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
            @Valid @RequestBody TransferRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {

        Long senderId = SecurityUtils.currentUserId();
        var result = idempotencyService.execute(senderId, idempotencyKey, "POST /api/transfers",
                request, TransactionResponse.class,
                () -> transactionMapper.toResponse(transferService.transfer(
                        senderId, request.receiverId(), request.amount(), request.description())));

        return ResponseEntity.ok(ApiResponse.success(result.value(),
                result.replayed() ? "Replayed (idempotent)" : "Transfer successful"));
    }
}
