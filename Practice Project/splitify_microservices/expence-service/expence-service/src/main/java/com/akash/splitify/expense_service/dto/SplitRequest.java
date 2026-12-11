package com.akash.splitify.expense_service.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SplitRequest {

    @NotNull(message = "userId is required in splits")
    private Long userId;

    // EQUAL: not needed | EXACT: the amount | PERCENTAGE: the percent
    private BigDecimal value;
}