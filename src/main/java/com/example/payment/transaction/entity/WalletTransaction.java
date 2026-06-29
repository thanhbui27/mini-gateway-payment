package com.example.payment.transaction.entity;

import com.example.payment.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * High-level record of a money movement. Each transaction is backed by one or
 * more {@link LedgerEntry} rows that capture the per-wallet debit/credit detail.
 */
@Entity
@Table(name = "wallet_transactions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_wallet_tx_code", columnNames = "transaction_code")
}, indexes = {
        @Index(name = "idx_wallet_tx_type", columnList = "type"),
        @Index(name = "idx_wallet_tx_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletTransaction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_code", nullable = false, unique = true, length = 40)
    private String transactionCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    /** Initiating user (sender / actor). Nullable for system transactions. */
    @Column(name = "initiator_user_id")
    private Long initiatorUserId;

    /** Counterparty user (receiver) for transfers. */
    @Column(name = "counterparty_user_id")
    private Long counterpartyUserId;

    /** Optional link back to a payment when type is PAYMENT/REFUND. */
    @Column(name = "payment_id")
    private Long paymentId;

    @Column(length = 255)
    private String description;
}
