package com.example.bank.exception;

public class InsufficientFundsException extends BusinessException {

    public InsufficientFundsException() {
        super("Insufficient funds");
    }
}
