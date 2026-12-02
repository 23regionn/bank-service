package com.example.bank.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransferResponse {

    private Long fromUserId;
    private Long toUserId;
    private BigDecimal amount;
    /** Sender's balance after the transfer */
    private BigDecimal balance;
}
