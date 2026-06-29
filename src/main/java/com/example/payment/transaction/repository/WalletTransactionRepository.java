package com.example.payment.transaction.repository;

import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    Page<WalletTransaction> findByInitiatorUserIdOrCounterpartyUserId(Long initiatorUserId,
                                                                      Long counterpartyUserId,
                                                                      Pageable pageable);

    long countByTypeAndStatus(TransactionType type, TransactionStatus status);
}
