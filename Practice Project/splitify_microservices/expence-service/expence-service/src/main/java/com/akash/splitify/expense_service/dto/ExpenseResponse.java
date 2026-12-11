package com.akash.splitify.expense_service.dto;

import com.akash.splitify.expense_service.enums.SplitType;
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
    private SplitType splitType;
    private LocalDateTime createdAt;
    private List<SplitResponse> splits;
}