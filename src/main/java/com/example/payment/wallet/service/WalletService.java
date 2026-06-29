package com.example.payment.wallet.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import com.example.payment.transaction.service.TransactionService;
import com.example.payment.wallet.entity.Wallet;
import com.example.payment.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Wallet money operations. Every balance change is atomic and produces a
 * WalletTransaction plus matching ledger entries.
 */
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final LedgerService ledgerService;
    private final TransactionService transactionService;
    private final AuditService auditService;

    /** Creates the default wallet that every user owns after registration. */
    @Transactional
    public Wallet createDefaultWallet(Long userId) {
        Wallet wallet = Wallet.builder()
                .userId(userId)
                .availableBalance(MoneyUtils.ZERO)
                .pendingBalance(MoneyUtils.ZERO)
                .frozenBalance(MoneyUtils.ZERO)
                .currency("USD")
                .build();
        return walletRepository.save(wallet);
    }

    @Transactional(readOnly = true)
    public Wallet getByUserId(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND, "Wallet not found"));
    }

    /**
     * Adds funds to a wallet (simulated external top-up).
     */
    @Transactional
    public WalletTransaction topUp(Long userId, BigDecimal amount, String description) {
        validatePositive(amount);
        Wallet wallet = ledgerService.lockWalletByUserId(userId);

        WalletTransaction tx = transactionService.create(TransactionType.TOP_UP, amount, wallet.getCurrency(),
                userId, null, null, description, TransactionStatus.PENDING);

        ledgerService.credit(wallet, tx.getId(), amount);
        transactionService.updateStatus(tx, TransactionStatus.SUCCESS);

        auditService.log(userId, AuditAction.TOP_UP, "WALLET", String.valueOf(wallet.getId()),
                "amount=" + MoneyUtils.normalize(amount));
        return tx;
    }

    /**
     * Withdraws funds from a wallet. Fails if available balance is insufficient.
     */
    @Transactional
    public WalletTransaction withdraw(Long userId, BigDecimal amount, String description) {
        validatePositive(amount);
        Wallet wallet = ledgerService.lockWalletByUserId(userId);

        WalletTransaction tx = transactionService.create(TransactionType.WITHDRAW, amount, wallet.getCurrency(),
                userId, null, null, description, TransactionStatus.PENDING);

        // debit throws INSUFFICIENT_BALANCE if not enough funds, rolling back the tx
        ledgerService.debit(wallet, tx.getId(), amount);
        transactionService.updateStatus(tx, TransactionStatus.SUCCESS);

        auditService.log(userId, AuditAction.WITHDRAW, "WALLET", String.valueOf(wallet.getId()),
                "amount=" + MoneyUtils.normalize(amount));
        return tx;
    }

    private void validatePositive(BigDecimal amount) {
        if (!MoneyUtils.isPositive(amount)) {
            throw new BusinessException(ErrorCode.INVALID_AMOUNT, "Amount must be greater than zero");
        }
    }
}
