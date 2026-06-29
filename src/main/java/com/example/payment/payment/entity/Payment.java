package com.example.payment.payment.entity;

import com.example.payment.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payment_code", columnNames = "payment_code"),
        @UniqueConstraint(name = "uk_payment_merchant_order", columnNames = {"merchant_id", "order_id"})
}, indexes = {
        @Index(name = "idx_payment_status", columnList = "status"),
        @Index(name = "idx_payment_merchant", columnList = "merchant_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_code", nullable = false, unique = true, length = 40)
    private String paymentCode;

    @Column(name = "merchant_id", nullable = false)
    private Long merchantId;

    @Column(name = "order_id", nullable = false, length = 100)
    private String orderId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    /** Total amount refunded so far (0..amount). */
    @Column(name = "refunded_amount", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "USD";

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "callback_url", length = 500)
    private String callbackUrl;

    /** The user who paid this payment (set on successful pay). */
    @Column(name = "payer_user_id")
    private Long payerUserId;

    @Column(name = "paid_at")
    private Instant paidAt;
}
