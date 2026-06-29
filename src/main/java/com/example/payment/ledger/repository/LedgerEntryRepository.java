package com.example.payment.ledger.repository;

import com.example.payment.ledger.entity.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByWalletTransactionId(Long walletTransactionId);

    Page<LedgerEntry> findByWalletId(Long walletId, Pageable pageable);
}
