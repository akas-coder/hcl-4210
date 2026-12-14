package com.akash.splitify.group_service.dto;

import java.math.BigDecimal;

public class UserBalanceDto {

    private Long userId;
    private BigDecimal netAmount;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public void setNetAmount(BigDecimal netAmount) {
        this.netAmount = netAmount;
    }
}
