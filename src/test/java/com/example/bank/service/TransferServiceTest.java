package com.example.bank.service;

import com.example.bank.dto.TransferResponse;
import com.example.bank.entity.Account;
import com.example.bank.entity.User;
import com.example.bank.exception.BusinessException;
import com.example.bank.exception.InsufficientFundsException;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private TransferService transferService;

    @Test
    void transfersMoneyBetweenAccounts() {
        Account from = account(1L, "100.00");
        Account to = account(2L, "50.00");
        mockLock(from, to);

        TransferResponse response = transferService.transfer(1L, 2L, new BigDecimal("30.25"));

        assertThat(from.getBalance()).isEqualByComparingTo("69.75");
        assertThat(to.getBalance()).isEqualByComparingTo("80.25");
        assertThat(response.getAmount()).isEqualByComparingTo("30.25");
        assertThat(response.getBalance()).isEqualByComparingTo("69.75");
    }

    @Test
    void allowsTransferOfWholeBalance() {
        Account from = account(1L, "100.00");
        Account to = account(2L, "0.00");
        mockLock(from, to);

        transferService.transfer(1L, 2L, new BigDecimal("100"));

        assertThat(from.getBalance()).isEqualByComparingTo("0");
        assertThat(to.getBalance()).isEqualByComparingTo("100");
    }

    @Test
    void rejectsTransferWhenFundsAreInsufficient() {
        Account from = account(1L, "10.00");
        Account to = account(2L, "50.00");
        mockLock(from, to);

        assertThatThrownBy(() -> transferService.transfer(1L, 2L, new BigDecimal("10.01")))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(from.getBalance()).isEqualByComparingTo("10.00");
        assertThat(to.getBalance()).isEqualByComparingTo("50.00");
    }

    @Test
    void locksAccountsInAscendingUserIdOrder() {
        Account low = account(1L, "100.00");
        Account high = account(2L, "100.00");
        mockLock(low, high);

        // transfer in the "reverse" direction must still lock user 1 first
        transferService.transfer(2L, 1L, BigDecimal.TEN);

        InOrder order = inOrder(accountRepository);
        order.verify(accountRepository).findByUserIdForUpdate(1L);
        order.verify(accountRepository).findByUserIdForUpdate(2L);
        assertThat(high.getBalance()).isEqualByComparingTo("90.00");
        assertThat(low.getBalance()).isEqualByComparingTo("110.00");
    }

    @Test
    void rejectsTransferToSelf() {
        assertThatThrownBy(() -> transferService.transfer(1L, 1L, BigDecimal.ONE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("same account");
        verify(accountRepository, never()).findByUserIdForUpdate(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.01"})
    void rejectsNonPositiveAmount(String amount) {
        assertThatThrownBy(() -> transferService.transfer(1L, 2L, new BigDecimal(amount)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("positive");
        verify(accountRepository, never()).findByUserIdForUpdate(any());
    }

    @Test
    void rejectsNullAmount() {
        assertThatThrownBy(() -> transferService.transfer(1L, 2L, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsAmountWithMoreThanTwoDecimals() {
        assertThatThrownBy(() -> transferService.transfer(1L, 2L, new BigDecimal("1.001")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("decimal");
    }

    @Test
    void acceptsTrailingZerosBeyondScale() {
        Account from = account(1L, "100.00");
        Account to = account(2L, "0.00");
        mockLock(from, to);

        TransferResponse response = transferService.transfer(1L, 2L, new BigDecimal("1.500"));

        assertThat(response.getAmount()).isEqualByComparingTo("1.50");
        assertThat(response.getAmount().scale()).isEqualTo(2);
    }

    @Test
    void failsWhenRecipientDoesNotExist() {
        Account from = account(1L, "100.00");
        when(accountRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(from));
        when(accountRepository.findByUserIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(1L, 99L, BigDecimal.ONE))
                .isInstanceOf(NotFoundException.class);
        assertThat(from.getBalance()).isEqualByComparingTo("100.00");
    }

    private void mockLock(Account... accounts) {
        for (Account account : accounts) {
            when(accountRepository.findByUserIdForUpdate(account.getUser().getId())).thenReturn(Optional.of(account));
        }
    }

    private static Account account(Long userId, String balance) {
        User user = new User();
        user.setId(userId);
        Account account = new Account(new BigDecimal(balance));
        user.setAccount(account);
        return account;
    }
}
