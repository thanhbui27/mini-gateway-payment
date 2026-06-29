package com.example.payment.transaction.mapper;

import com.example.payment.transaction.dto.response.TransactionResponse;
import com.example.payment.transaction.entity.WalletTransaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(WalletTransaction tx) {
        return TransactionResponse.builder()
                .id(tx.getId())
                .transactionCode(tx.getTransactionCode())
                .type(tx.getType().name())
                .amount(tx.getAmount())
                .currency(tx.getCurrency())
                .status(tx.getStatus().name())
                .initiatorUserId(tx.getInitiatorUserId())
                .counterpartyUserId(tx.getCounterpartyUserId())
                .paymentId(tx.getPaymentId())
                .description(tx.getDescription())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
