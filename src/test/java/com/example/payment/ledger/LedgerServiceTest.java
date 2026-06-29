package com.example.payment.ledger;

import com.example.payment.common.exception.BusinessException;
import com.example.payment.common.exception.ErrorCode;
import com.example.payment.ledger.entity.EntryType;
import com.example.payment.ledger.entity.LedgerEntry;
import com.example.payment.ledger.repository.LedgerEntryRepository;
import com.example.payment.ledger.service.LedgerService;
import com.example.payment.wallet.entity.Wallet;
import com.example.payment.wallet.entity.WalletStatus;
import com.example.payment.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LedgerServiceTest {

    @Mock
    WalletRepository walletRepository;
    @Mock
    LedgerEntryRepository ledgerEntryRepository;

    @InjectMocks
    LedgerService ledgerService;

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = Wallet.builder()
                .id(1L)
                .userId(1L)
                .availableBalance(new BigDecimal("100.00"))
                .pendingBalance(BigDecimal.ZERO)
                .frozenBalance(BigDecimal.ZERO)
                .currency("USD")
                .status(WalletStatus.ACTIVE)
                .build();
        when(ledgerEntryRepository.save(any(LedgerEntry.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void credit_increasesBalance_andRecordsEntry() {
        LedgerEntry entry = ledgerService.credit(wallet, 10L, new BigDecimal("50.00"));

        assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("150.00");
        assertThat(entry.getEntryType()).isEqualTo(EntryType.CREDIT);
        assertThat(entry.getBalanceBefore()).isEqualByComparingTo("100.00");
        assertThat(entry.getBalanceAfter()).isEqualByComparingTo("150.00");
    }

    @Test
    void debit_decreasesBalance_andRecordsEntry() {
        LedgerEntry entry = ledgerService.debit(wallet, 10L, new BigDecimal("40.00"));

        assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("60.00");
        assertThat(entry.getEntryType()).isEqualTo(EntryType.DEBIT);
        assertThat(entry.getBalanceAfter()).isEqualByComparingTo("60.00");
    }

    @Test
    void debit_throwsWhenInsufficientBalance() {
        assertThatThrownBy(() -> ledgerService.debit(wallet, 10L, new BigDecimal("200.00")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
    }

    @Test
    void credit_rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> ledgerService.credit(wallet, 10L, BigDecimal.ZERO))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_AMOUNT);
    }
}
