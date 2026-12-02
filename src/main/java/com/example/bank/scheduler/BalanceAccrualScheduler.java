package com.example.bank.scheduler;

import com.example.bank.service.BalanceAccrualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.balance-accrual", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BalanceAccrualScheduler {

    private final BalanceAccrualService balanceAccrualService;

    @Scheduled(fixedRateString = "${app.balance-accrual.interval}")
    @SchedulerLock(name = "balanceAccrual", lockAtLeastFor = "PT5S")
    public void accrue() {
        try {
            balanceAccrualService.accrue();
        } catch (RuntimeException ex) {
            log.error("Interest accrual failed", ex);
        }
    }
}
