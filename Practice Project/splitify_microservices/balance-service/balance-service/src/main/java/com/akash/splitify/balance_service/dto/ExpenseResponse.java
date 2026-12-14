package com.akash.splitify.balance_service.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class ExpenseResponse {

    private Long id;
    private Long groupId;
    private Long paidBy;
    private String description;
    private BigDecimal totalAmount;
    private String splitType;
    private LocalDateTime createdAt;
    private List<SplitResponse> splits;
}