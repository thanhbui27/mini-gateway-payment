package com.example.payment.payment.service;

import com.example.payment.audit.entity.AuditAction;
import com.example.payment.audit.service.AuditService;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.common.util.CodeGenerator;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.merchant.entity.Merchant;
import com.example.payment.merchant.service.MerchantService;
import com.example.payment.payment.dto.request.CreatePaymentRequest;
import com.example.payment.payment.entity.Payment;
import com.example.payment.payment.entity.PaymentStatus;
import com.example.payment.payment.repository.PaymentRepository;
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

import java.time.Instant;

/**
 * Payment gateway operations: merchants create payments, users pay them with
 * their wallet, and either side can cancel a pending payment.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MerchantService merchantService;
    private final LedgerService ledgerService;
    private final TransactionService transactionService;
    private final WebhookService webhookService;
    private final AuditService auditService;

    @Transactional
    public Payment createPayment(Long merchantUserId, CreatePaymentRequest request) {
        Merchant merchant = merchantService.getByUserId(merchantUserId);

        String callbackUrl = request.callbackUrl() != null
                ? request.callbackUrl()
                : merchant.getDefaultCallbackUrl();

        Payment payment = Payment.builder()
                .paymentCode(CodeGenerator.generate("PAY"))
                .merchantId(merchant.getId())
                .orderId(request.orderId())
                .amount(MoneyUtils.normalize(request.amount()))
                .refundedAmount(MoneyUtils.ZERO)
                .currency("USD")
                .description(request.description())
                .status(PaymentStatus.PENDING)
                .callbackUrl(callbackUrl)
                .build();
        payment = paymentRepository.save(payment);

        auditService.log(merchantUserId, AuditAction.CREATE_PAYMENT, "PAYMENT", payment.getPaymentCode(),
                "orderId=" + payment.getOrderId() + ";amount=" + payment.getAmount());
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment getByCode(String paymentCode) {
        return paymentRepository.findByPaymentCode(paymentCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found"));
    }

    /**
     * A user pays a pending payment from their wallet. On success the funds
     * settle into the merchant owner's wallet and a PAYMENT_SUCCESS webhook is
     * queued. If the payer has insufficient funds the payment is marked FAILED.
     */
    @Transactional
    public Payment pay(String paymentCode, Long payerUserId) {
        Payment payment = paymentRepository.findByPaymentCodeForUpdate(paymentCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found"));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException(ErrorCode.PAYMENT_INVALID_STATE,
                    "Only PENDING payments can be paid (current: " + payment.getStatus() + ")");
        }

        Merchant merchant = merchantService.getById(payment.getMerchantId());
        if (merchant.getUserId().equals(payerUserId)) {
            throw new BusinessException(ErrorCode.PAYMENT_INVALID_STATE, "Merchant cannot pay their own payment");
        }

        payment.setStatus(PaymentStatus.PROCESSING);

        WalletTransaction tx = transactionService.create(TransactionType.PAYMENT, payment.getAmount(),
                payment.getCurrency(), payerUserId, merchant.getUserId(), payment.getId(),
                "Payment " + payment.getPaymentCode(), TransactionStatus.PENDING);

        // Lock both wallets in deterministic order to avoid deadlocks.
        Wallet payerWallet;
        Wallet merchantWallet;
        if (payerUserId < merchant.getUserId()) {
            payerWallet = ledgerService.lockWalletByUserId(payerUserId);
            merchantWallet = ledgerService.lockWalletByUserId(merchant.getUserId());
        } else {
            merchantWallet = ledgerService.lockWalletByUserId(merchant.getUserId());
            payerWallet = ledgerService.lockWalletByUserId(payerUserId);
        }

        // Insufficient balance -> mark payment + transaction FAILED and queue a
        // PAYMENT_FAILED webhook. We must not roll back so the FAILED state persists.
        if (payerWallet.getAvailableBalance().compareTo(payment.getAmount()) < 0) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            transactionService.updateStatus(tx, TransactionStatus.FAILED);
            webhookService.createEvent(payment, WebhookEventType.PAYMENT_FAILED);
            auditService.log(payerUserId, AuditAction.PAY_PAYMENT, "PAYMENT", payment.getPaymentCode(),
                    "result=FAILED;reason=INSUFFICIENT_BALANCE");
            return payment;
        }

        // Double-entry: payer DEBIT, merchant CREDIT.
        ledgerService.debit(payerWallet, tx.getId(), payment.getAmount());
        ledgerService.credit(merchantWallet, tx.getId(), payment.getAmount());

        transactionService.updateStatus(tx, TransactionStatus.SUCCESS);

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPayerUserId(payerUserId);
        payment.setPaidAt(Instant.now());
        paymentRepository.save(payment);

        webhookService.createEvent(payment, WebhookEventType.PAYMENT_SUCCESS);
        auditService.log(payerUserId, AuditAction.PAY_PAYMENT, "PAYMENT", payment.getPaymentCode(),
                "result=SUCCESS;amount=" + payment.getAmount());
        return payment;
    }

    @Transactional
    public Payment cancel(String paymentCode, Long actorUserId) {
        Payment payment = paymentRepository.findByPaymentCodeForUpdate(paymentCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found"));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException(ErrorCode.PAYMENT_INVALID_STATE,
                    "Only PENDING payments can be cancelled (current: " + payment.getStatus() + ")");
        }
        payment.setStatus(PaymentStatus.CANCELLED);
        paymentRepository.save(payment);

        auditService.log(actorUserId, AuditAction.CANCEL_PAYMENT, "PAYMENT", payment.getPaymentCode(), null);
        return payment;
    }
}
