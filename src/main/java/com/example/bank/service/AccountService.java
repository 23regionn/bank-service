package com.example.bank.service;

import com.example.bank.dto.BalanceResponse;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public BalanceResponse getBalance(Long userId) {
        return accountRepository.findByUserId(userId)
                .map(a -> new BalanceResponse(userId, a.getBalance()))
                .orElseThrow(() -> new NotFoundException("Account of user " + userId + " not found"));
    }
}
