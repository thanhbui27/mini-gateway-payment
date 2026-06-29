package com.example.payment.transaction.controller;

import com.example.payment.common.response.ApiResponse;
import com.example.payment.common.response.PageResponse;
import com.example.payment.common.security.SecurityUtils;
import com.example.payment.transaction.dto.response.TransactionResponse;
import com.example.payment.transaction.mapper.TransactionMapper;
import com.example.payment.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction", description = "Transaction history")
public class TransactionController {

    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;

    @GetMapping
    @Operation(summary = "List the current user's transactions")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> myTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<?> result = transactionService.findForUser(SecurityUtils.currentUserId(), pageable);
        @SuppressWarnings("unchecked")
        var typed = (Page<com.example.payment.transaction.entity.WalletTransaction>) result;
        return ResponseEntity.ok(ApiResponse.success(
                PageResponse.from(typed, transactionMapper::toResponse)));
    }
}
