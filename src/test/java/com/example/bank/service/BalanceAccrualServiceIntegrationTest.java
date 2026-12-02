package com.example.bank.service;

import com.example.bank.AbstractIntegrationTest;
import com.example.bank.TestDataFactory;
import com.example.bank.entity.User;
import com.example.bank.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceAccrualServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BalanceAccrualService balanceAccrualService;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private TestDataFactory testData;

    @Test
    void increasesBalanceByTenPercentUpTo207PercentOfInitialDeposit() {
        User user = testData.createUser(new BigDecimal("100.00"));

        balanceAccrualService.accrue();
        assertThat(balanceOf(user)).isEqualByComparingTo("110.00");
        balanceAccrualService.accrue();
        assertThat(balanceOf(user)).isEqualByComparingTo("121.00");

        for (int i = 0; i < 10; i++) {
            balanceAccrualService.accrue();
        }
        assertThat(balanceOf(user)).isEqualByComparingTo("207.00");
    }

    private BigDecimal balanceOf(User user) {
        return accountRepository.findByUserId(user.getId()).orElseThrow().getBalance();
    }
}
