package com.example.payment.payment.repository;

import com.example.payment.payment.entity.Payment;
import com.example.payment.payment.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentCode(String paymentCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.paymentCode = :code")
    Optional<Payment> findByPaymentCodeForUpdate(@Param("code") String code);

    Page<Payment> findByMerchantId(Long merchantId, Pageable pageable);

    long countByStatus(PaymentStatus status);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status in " +
            "(com.example.payment.payment.entity.PaymentStatus.SUCCESS, " +
            "com.example.payment.payment.entity.PaymentStatus.PARTIALLY_REFUNDED, " +
            "com.example.payment.payment.entity.PaymentStatus.REFUNDED)")
    BigDecimal totalPaymentVolume();

    @Query("select coalesce(sum(p.refundedAmount), 0) from Payment p")
    BigDecimal totalRefundedAmount();
}
