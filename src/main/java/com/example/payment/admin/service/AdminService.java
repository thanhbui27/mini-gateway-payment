package com.example.payment.admin.service;

import com.example.payment.admin.dto.response.AdminOverviewResponse;
import com.example.payment.common.util.MoneyUtils;
import com.example.payment.payment.entity.PaymentStatus;
import com.example.payment.payment.repository.PaymentRepository;
import com.example.payment.user.repository.UserRepository;
import com.example.payment.wallet.repository.WalletRepository;
import com.example.payment.webhook.entity.WebhookStatus;
import com.example.payment.webhook.repository.WebhookEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PaymentRepository paymentRepository;
    private final WebhookEventRepository webhookEventRepository;

    @Transactional(readOnly = true)
    public AdminOverviewResponse overview() {
        return AdminOverviewResponse.builder()
                .totalUsers(userRepository.count())
                .totalWallets(walletRepository.count())
                .totalPaymentVolume(MoneyUtils.normalize(paymentRepository.totalPaymentVolume()))
                .totalSuccessfulPayments(paymentRepository.countByStatus(PaymentStatus.SUCCESS)
                        + paymentRepository.countByStatus(PaymentStatus.PARTIALLY_REFUNDED)
                        + paymentRepository.countByStatus(PaymentStatus.REFUNDED))
                .totalFailedPayments(paymentRepository.countByStatus(PaymentStatus.FAILED))
                .totalRefundAmount(MoneyUtils.normalize(paymentRepository.totalRefundedAmount()))
                .pendingWebhookCount(webhookEventRepository.countByStatus(WebhookStatus.PENDING))
                .build();
    }
}
