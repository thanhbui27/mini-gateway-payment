package com.example.payment.ledger.service;

import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.ledger.entity.EntryType;
import com.example.payment.ledger.entity.LedgerEntry;
import com.example.payment.ledger.repository.LedgerEntryRepository;
import com.example.payment.wallet.entity.Wallet;
import com.example.payment.wallet.entity.WalletStatus;
import com.example.payment.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Core money engine. Every balance mutation must go through here so that a
 * matching {@link LedgerEntry} (with balanceBefore/balanceAfter) is recorded.
 *
 * All public methods must be called inside an active @Transactional boundary
 * owned by the calling service so that the wallet update and the ledger write
 * commit or roll back together.
 */
@Service
@RequiredArgsConstructor
public class LedgerService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    /**
     * Loads a wallet with a pessimistic write lock for safe read-modify-write.
     */
    public Wallet lockWalletByUserId(Long userId) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND, "Wallet not found"));
        ensureActive(wallet);
        return wallet;
    }

    public Wallet lockWalletById(Long walletId) {
        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND, "Wallet not found"));
        ensureActive(wallet);
        return wallet;
    }

    private void ensureActive(Wallet wallet) {
        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.WALLET_INACTIVE, "Wallet is not active");
        }
    }

    /**
     * Credits the wallet available balance and records a CREDIT ledger entry.
     */
    public LedgerEntry credit(Wallet wallet, Long transactionId, BigDecimal amount) {
        validateAmount(amount);
        BigDecimal before = MoneyUtils.normalize(wallet.getAvailableBalance());
        BigDecimal after = MoneyUtils.normalize(before.add(amount));
        wallet.setAvailableBalance(after);
        walletRepository.save(wallet);
        return recordEntry(wallet.getId(), transactionId, EntryType.CREDIT, amount, before, after);
    }

    /**
     * Debits the wallet available balance, enforcing sufficient funds, and
     * records a DEBIT ledger entry.
     */
    public LedgerEntry debit(Wallet wallet, Long transactionId, BigDecimal amount) {
        validateAmount(amount);
        BigDecimal before = MoneyUtils.normalize(wallet.getAvailableBalance());
        if (before.compareTo(amount) < 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_BALANCE, "Insufficient available balance");
        }
        BigDecimal after = MoneyUtils.normalize(before.subtract(amount));
        wallet.setAvailableBalance(after);
        walletRepository.save(wallet);
        return recordEntry(wallet.getId(), transactionId, EntryType.DEBIT, amount, before, after);
    }

    private LedgerEntry recordEntry(Long walletId, Long transactionId, EntryType type,
                                    BigDecimal amount, BigDecimal before, BigDecimal after) {
        LedgerEntry entry = LedgerEntry.builder()
                .walletId(walletId)
                .walletTransactionId(transactionId)
                .entryType(type)
                .amount(MoneyUtils.normalize(amount))
                .balanceBefore(before)
                .balanceAfter(after)
                .build();
        return ledgerEntryRepository.save(entry);
    }

    private void validateAmount(BigDecimal amount) {
        if (!MoneyUtils.isPositive(amount)) {
            throw new BusinessException(ErrorCode.INVALID_AMOUNT, "Amount must be greater than zero");
        }
    }
}
