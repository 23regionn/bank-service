package com.example.bank.service;

import com.example.bank.dto.TransferResponse;
import com.example.bank.entity.Account;
import com.example.bank.exception.BusinessException;
import com.example.bank.exception.InsufficientFundsException;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private static final int MONEY_SCALE = 2;

    private final AccountRepository accountRepository;

    /**
     * Both accounts are locked (SELECT ... FOR UPDATE) in ascending user id order,
     * so opposite transfers A -> B and B -> A can't deadlock.
     */
    @Transactional
    public TransferResponse transfer(Long fromUserId, Long toUserId, BigDecimal amount) {
        validate(fromUserId, toUserId, amount);
        BigDecimal value = amount.setScale(MONEY_SCALE);

        Long firstId = Math.min(fromUserId, toUserId);
        Long secondId = Math.max(fromUserId, toUserId);
        Account first = lockAccount(firstId);
        Account second = lockAccount(secondId);
        Account from = first.getUser().getId().equals(fromUserId) ? first : second;
        Account to = from == first ? second : first;

        if (from.getBalance().compareTo(value) < 0) {
            log.warn("Transfer {} -> {} of {} rejected: insufficient funds", fromUserId, toUserId, value);
            throw new InsufficientFundsException();
        }

        from.setBalance(from.getBalance().subtract(value));
        to.setBalance(to.getBalance().add(value));

        log.info("Transfer {} -> {} of {} completed", fromUserId, toUserId, value);
        return new TransferResponse(fromUserId, toUserId, value, from.getBalance());
    }

    private void validate(Long fromUserId, Long toUserId, BigDecimal amount) {
        if (fromUserId == null || toUserId == null) {
            throw new BusinessException("Sender and recipient are required");
        }
        if (fromUserId.equals(toUserId)) {
            throw new BusinessException("Transfer to the same account is not allowed");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessException("Transfer amount must be positive");
        }
        if (amount.stripTrailingZeros().scale() > MONEY_SCALE) {
            throw new BusinessException("Transfer amount can't have more than 2 decimal places");
        }
    }

    private Account lockAccount(Long userId) {
        return accountRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("Account of user " + userId + " not found"));
    }
}
