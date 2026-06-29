package com.example.payment.refund.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.util.CodeGenerator;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.merchant.entity.Merchant;
import com.example.payment.merchant.service.MerchantService;
import com.example.payment.payment.entity.Payment;
import com.example.payment.payment.entity.PaymentStatus;
import com.example.payment.payment.repository.PaymentRepository;
import com.example.payment.refund.dto.response.RefundResponse;
import com.example.payment.refund.entity.Refund;
import com.example.payment.refund.repository.RefundRepository;
import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import com.example.payment.transaction.service.TransactionService;
import com.example.payment.wallet.entity.Wallet;
import com.example.payment.webhook.entity.WebhookEventType;
import com.example.payment.webhook.service.WebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Refund processing. Supports full and partial refunds and keeps the payment
 * status consistent (REFUNDED / PARTIALLY_REFUNDED).
 */
@Service
@RequiredArgsConstructor
public class RefundService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final MerchantService merchantService;
    private final LedgerService ledgerService;
    private final TransactionService transactionService;
    private final WebhookService webhookService;
    private final AuditService auditService;

    /**
     * Refunds (part of) a payment back to the original payer. Money flows from
     * the merchant wallet back to the payer wallet via double-entry ledger.
     */
    @Transactional
    public RefundResponse refund(String paymentCode, BigDecimal amount, String reason, Long actorUserId) {
        Payment payment = paymentRepository.findByPaymentCodeForUpdate(paymentCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found"));

        if (payment.getStatus() != PaymentStatus.SUCCESS
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new BusinessException(ErrorCode.REFUND_NOT_ALLOWED,
                    "Only SUCCESS or PARTIALLY_REFUNDED payments can be refunded");
        }
        if (!MoneyUtils.isPositive(amount)) {
            throw new BusinessException(ErrorCode.INVALID_AMOUNT, "Refund amount must be greater than zero");
        }

        BigDecimal refundAmount = MoneyUtils.normalize(amount);
        BigDecimal alreadyRefunded = MoneyUtils.normalize(payment.getRefundedAmount());
        BigDecimal remaining = payment.getAmount().subtract(alreadyRefunded);
        if (refundAmount.compareTo(remaining) > 0) {
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_EXCEEDED,
                    "Refund amount exceeds remaining refundable amount (" + remaining + ")");
        }

        Merchant merchant = merchantService.getById(payment.getMerchantId());
        Long payerUserId = payment.getPayerUserId();

        WalletTransaction tx = transactionService.create(TransactionType.REFUND, refundAmount,
                payment.getCurrency(), merchant.getUserId(), payerUserId, payment.getId(),
                "Refund " + payment.getPaymentCode(), TransactionStatus.PENDING);

        // Lock both wallets deterministically.
        Wallet merchantWallet;
        Wallet payerWallet;
        if (merchant.getUserId() < payerUserId) {
            merchantWallet = ledgerService.lockWalletByUserId(merchant.getUserId());
            payerWallet = ledgerService.lockWalletByUserId(payerUserId);
        } else {
            payerWallet = ledgerService.lockWalletByUserId(payerUserId);
            merchantWallet = ledgerService.lockWalletByUserId(merchant.getUserId());
        }

        // Double-entry: merchant DEBIT (gives money back), payer CREDIT.
        ledgerService.debit(merchantWallet, tx.getId(), refundAmount);
        ledgerService.credit(payerWallet, tx.getId(), refundAmount);
        transactionService.updateStatus(tx, TransactionStatus.SUCCESS);

        // Update payment refunded total and status.
        BigDecimal newRefunded = MoneyUtils.normalize(alreadyRefunded.add(refundAmount));
        payment.setRefundedAmount(newRefunded);
        payment.setStatus(newRefunded.compareTo(payment.getAmount()) >= 0
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED);
        paymentRepository.save(payment);

        Refund refund = refundRepository.save(Refund.builder()
                .refundCode(CodeGenerator.generate("RFD"))
                .paymentId(payment.getId())
                .amount(refundAmount)
                .reason(reason)
                .initiatedByUserId(actorUserId)
                .build());

        webhookService.createEvent(payment, WebhookEventType.PAYMENT_REFUNDED);
        auditService.log(actorUserId, AuditAction.REFUND, "PAYMENT", payment.getPaymentCode(),
                "amount=" + refundAmount + ";totalRefunded=" + newRefunded);

        return RefundResponse.builder()
                .id(refund.getId())
                .refundCode(refund.getRefundCode())
                .paymentId(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .amount(refundAmount)
                .totalRefundedAmount(newRefunded)
                .paymentStatus(payment.getStatus().name())
                .reason(reason)
                .createdAt(refund.getCreatedAt())
                .build();
    }
}
