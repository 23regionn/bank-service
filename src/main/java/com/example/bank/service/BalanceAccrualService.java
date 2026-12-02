package com.example.bank.service;

import com.example.bank.repository.AccountRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
public class BalanceAccrualService {

    private final AccountRepository accountRepository;
    private final BigDecimal rate;
    private final BigDecimal maxRatio;

    public BalanceAccrualService(AccountRepository accountRepository,
                                 @Value("${app.balance-accrual.rate}") BigDecimal rate,
                                 @Value("${app.balance-accrual.max-ratio}") BigDecimal maxRatio) {
        this.accountRepository = accountRepository;
        this.rate = rate;
        this.maxRatio = maxRatio;
    }

    @Transactional
    public int accrue() {
        int updated = accountRepository.accrueInterest(rate, maxRatio);
        if (updated > 0) {
            log.info("Interest accrued on {} accounts", updated);
        } else {
            log.debug("No accounts eligible for interest accrual");
        }
        return updated;
    }
}
