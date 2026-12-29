package com.akash.splitify.core_service.dto;
import com.akash.splitify.core_service.enums.SplitType;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class ExpenseResponse {
    private Long id;
    private Long groupId;
    private Long paidBy;
    private Long createdBy;
    private String description;
    private String category;
    private String notes;
    private String receiptImage;
    private LocalDate expenseDate;
    private BigDecimal totalAmount;
    private SplitType splitType;
    private boolean deleted;
    private Long deletedBy;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<SplitResponse> splits;
}
