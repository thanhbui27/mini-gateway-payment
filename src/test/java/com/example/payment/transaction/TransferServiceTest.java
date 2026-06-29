package com.example.payment.transaction;

import com.example.payment.audit.service.AuditService;
import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.transaction.entity.TransactionStatus;
import com.example.payment.transaction.entity.TransactionType;
import com.example.payment.transaction.entity.WalletTransaction;
import com.example.payment.transaction.service.TransactionService;
import com.example.payment.transaction.service.TransferService;
import com.example.payment.user.repository.UserRepository;
import com.example.payment.wallet.entity.Wallet;
import com.example.payment.wallet.entity.WalletStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock LedgerService ledgerService;
    @Mock TransactionService transactionService;
    @Mock UserRepository userRepository;
    @Mock AuditService auditService;

    @InjectMocks TransferService transferService;

    private Wallet wallet(Long userId, String balance) {
        return Wallet.builder()
                .id(userId)
                .userId(userId)
                .availableBalance(new BigDecimal(balance))
                .currency("USD")
                .status(WalletStatus.ACTIVE)
                .build();
    }

    @Test
    void transfer_success_debitsSenderAndCreditsReceiver() {
        Wallet sender = wallet(1L, "100.00");
        Wallet receiver = wallet(2L, "0.00");
        when(userRepository.existsById(2L)).thenReturn(true);
        when(ledgerService.lockWalletByUserId(1L)).thenReturn(sender);
        when(ledgerService.lockWalletByUserId(2L)).thenReturn(receiver);
        WalletTransaction tx = WalletTransaction.builder().id(5L).type(TransactionType.TRANSFER)
                .status(TransactionStatus.PENDING).amount(new BigDecimal("30.00")).build();
        when(transactionService.create(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(tx);

        transferService.transfer(1L, 2L, new BigDecimal("30.00"), "test");

        verify(ledgerService).debit(sender, 5L, new BigDecimal("30.00"));
        verify(ledgerService).credit(receiver, 5L, new BigDecimal("30.00"));
        verify(transactionService).updateStatus(tx, TransactionStatus.SUCCESS);
    }

    @Test
    void transfer_toSelf_isRejected() {
        assertThatThrownBy(() -> transferService.transfer(1L, 1L, new BigDecimal("10.00"), null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.SELF_TRANSFER_NOT_ALLOWED);
    }

    @Test
    void transfer_nonPositiveAmount_isRejected() {
        assertThatThrownBy(() -> transferService.transfer(1L, 2L, BigDecimal.ZERO, null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_AMOUNT);
    }

    @Test
    void transfer_insufficientBalance_propagatesAndRollsBack() {
        Wallet sender = wallet(1L, "10.00");
        Wallet receiver = wallet(2L, "0.00");
        when(userRepository.existsById(2L)).thenReturn(true);
        when(ledgerService.lockWalletByUserId(1L)).thenReturn(sender);
        when(ledgerService.lockWalletByUserId(2L)).thenReturn(receiver);
        WalletTransaction tx = WalletTransaction.builder().id(5L).build();
        when(transactionService.create(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(tx);
        doThrow(new BusinessException(ErrorCode.INSUFFICIENT_BALANCE, "no funds"))
                .when(ledgerService).debit(eq(sender), eq(5L), any());

        assertThatThrownBy(() -> transferService.transfer(1L, 2L, new BigDecimal("50.00"), null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);

        verify(ledgerService, never()).credit(any(), any(), any());
    }
}
