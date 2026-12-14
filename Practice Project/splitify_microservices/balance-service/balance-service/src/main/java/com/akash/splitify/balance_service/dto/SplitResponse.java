package com.akash.splitify.balance_service.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class SplitResponse {

    private Long userId;
    private BigDecimal amount;
}