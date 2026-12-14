package com.akash.splitify.balance_service.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DebtResponse {

    private Long fromUserId;
    private Long toUserId;
    private BigDecimal amount;
}