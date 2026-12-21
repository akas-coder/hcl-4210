package com.akash.splitify.settlement_service.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class SettlementResponse {

    private Long id;
    private Long groupId;
    private Long paidBy;
    private Long paidTo;
    private BigDecimal amount;
    private String paymentMethod;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private LocalDateTime createdAt;
}