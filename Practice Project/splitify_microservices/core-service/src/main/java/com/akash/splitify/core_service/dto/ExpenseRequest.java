package com.akash.splitify.core_service.dto;

import com.akash.splitify.core_service.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class ExpenseRequest {

    @NotNull(message = "groupId is required")
    private Long groupId;

    @NotNull(message = "paidBy is required")
    private Long paidBy;

    @NotBlank(message = "Description is required")
    private String description;

    private String category;
    private String notes;
    private String receiptImage;
    private LocalDate expenseDate;

    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Total amount must be greater than 0")
    private BigDecimal totalAmount;

    @NotNull(message = "Split type is required")
    private SplitType splitType;

    @NotEmpty(message = "At least one participant is required")
    @Valid
    private List<SplitRequest> splits;

    private String frontendUrl;
}
