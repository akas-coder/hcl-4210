package com.akash.splitify.settlement_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "settlements")
@Getter
@Setter
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long groupId;

    // the user who paid the money
    private Long paidBy;

    // the user who received the money
    private Long paidTo;

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    private String paymentMethod;
    private String razorpayOrderId;
    private String razorpayPaymentId;

    private LocalDateTime createdAt;
}