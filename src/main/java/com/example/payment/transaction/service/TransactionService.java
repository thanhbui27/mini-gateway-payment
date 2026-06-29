package com.example.payment.transaction.service;

import com.example.payment.common.util.CodeGenerator;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import com.example.payment.transaction.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Creates and updates {@link WalletTransaction} records that group ledger entries.
 */
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final WalletTransactionRepository transactionRepository;

    public WalletTransaction create(TransactionType type, BigDecimal amount, String currency,
                                    Long initiatorUserId, Long counterpartyUserId,
                                    Long paymentId, String description, TransactionStatus status) {
        WalletTransaction tx = WalletTransaction.builder()
                .transactionCode(CodeGenerator.generate("TX"))
                .type(type)
                .amount(MoneyUtils.normalize(amount))
                .currency(currency)
                .status(status)
                .initiatorUserId(initiatorUserId)
                .counterpartyUserId(counterpartyUserId)
                .paymentId(paymentId)
                .description(description)
                .build();
        return transactionRepository.save(tx);
    }

    public WalletTransaction updateStatus(WalletTransaction tx, TransactionStatus status) {
        tx.setStatus(status);
        return transactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public Page<WalletTransaction> findForUser(Long userId, Pageable pageable) {
        return transactionRepository.findByInitiatorUserIdOrCounterpartyUserId(userId, userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<WalletTransaction> findAll(Pageable pageable) {
        return transactionRepository.findAll(pageable);
    }
}
