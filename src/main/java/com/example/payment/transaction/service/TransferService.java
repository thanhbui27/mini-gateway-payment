package com.example.payment.transaction.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import com.example.payment.user.repository.UserRepository;
import com.example.payment.wallet.entity.Wallet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Peer-to-peer money transfer with double-entry ledger semantics.
 */
@Service
@RequiredArgsConstructor
public class TransferService {

    private final LedgerService ledgerService;
    private final TransactionService transactionService;
    private final UserRepository userRepository;
    private final AuditService auditService;

    /**
     * Moves money from sender to receiver atomically.
     * Sender wallet is DEBITed and receiver wallet is CREDITed under the same
     * WalletTransaction; any failure rolls back the whole operation.
     *
     * Wallets are locked in a deterministic order (lowest userId first) to
     * avoid deadlocks when two users transfer to each other concurrently.
     */
    @Transactional
    public WalletTransaction transfer(Long senderUserId, Long receiverUserId,
                                      BigDecimal amount, String description) {
        if (senderUserId.equals(receiverUserId)) {
            throw new BusinessException(ErrorCode.SELF_TRANSFER_NOT_ALLOWED, "Cannot transfer to yourself");
        }
        if (!MoneyUtils.isPositive(amount)) {
            throw new BusinessException(ErrorCode.INVALID_AMOUNT, "Amount must be greater than zero");
        }
        if (!userRepository.existsById(receiverUserId)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND, "Receiver not found");
        }

        Wallet senderWallet;
        Wallet receiverWallet;
        if (senderUserId < receiverUserId) {
            senderWallet = ledgerService.lockWalletByUserId(senderUserId);
            receiverWallet = ledgerService.lockWalletByUserId(receiverUserId);
        } else {
            receiverWallet = ledgerService.lockWalletByUserId(receiverUserId);
            senderWallet = ledgerService.lockWalletByUserId(senderUserId);
        }

        WalletTransaction tx = transactionService.create(TransactionType.TRANSFER, amount,
                senderWallet.getCurrency(), senderUserId, receiverUserId, null, description,
                TransactionStatus.PENDING);

        // Double-entry: sender DEBIT + receiver CREDIT under the same transaction.
        ledgerService.debit(senderWallet, tx.getId(), amount);
        ledgerService.credit(receiverWallet, tx.getId(), amount);

        transactionService.updateStatus(tx, TransactionStatus.SUCCESS);

        auditService.log(senderUserId, AuditAction.TRANSFER, "TRANSACTION", tx.getTransactionCode(),
                "to=" + receiverUserId + ";amount=" + MoneyUtils.normalize(amount));
        return tx;
    }
}
