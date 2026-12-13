package com.akash.splitify.settlement_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SettlementRequest {

    @NotNull(message = "groupId is required")
    private Long groupId;

    @NotNull(message = "paidBy is required")
    private Long paidBy;

    @NotNull(message = "paidTo is required")
    private Long paidTo;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;
}