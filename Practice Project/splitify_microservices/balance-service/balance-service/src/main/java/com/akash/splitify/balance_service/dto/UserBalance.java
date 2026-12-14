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
public class UserBalance {

    private Long userId;
    private BigDecimal netAmount;
    private BigDecimal totalPaid = BigDecimal.ZERO;
    private BigDecimal totalOwed = BigDecimal.ZERO;
    private int expenseCount = 0;

    public UserBalance(Long userId, BigDecimal netAmount) {
        this.userId = userId;
        this.netAmount = netAmount;
    }
}
