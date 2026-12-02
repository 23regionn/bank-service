package com.example.bank.controller;

import com.example.bank.dto.BalanceResponse;
import com.example.bank.dto.TransferRequest;
import com.example.bank.dto.TransferResponse;
import com.example.bank.service.AccountService;
import com.example.bank.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@Tag(name = "Account")
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final TransferService transferService;

    @Operation(summary = "Current user's balance")
    @GetMapping("/balance")
    public BalanceResponse balance(@AuthenticationPrincipal Long userId) {
        return accountService.getBalance(userId);
    }

    @Operation(summary = "Transfer money from the current user to another user")
    @PostMapping("/transfers")
    public TransferResponse transfer(@AuthenticationPrincipal Long userId, @Valid @RequestBody TransferRequest request) {
        return transferService.transfer(userId, request.getToUserId(), request.getValue());
    }
}
