package com.akash.splitify.expense_service.controller;

import com.akash.splitify.expense_service.dto.ExpenseRequest;
import com.akash.splitify.expense_service.dto.ExpenseResponse;
import com.akash.splitify.expense_service.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    @Autowired
    private ExpenseService expenseService;

    @PostMapping
    public ExpenseResponse createExpense(
            @Valid @RequestBody ExpenseRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return expenseService.createExpense(request, currentUserId);
    }

    @PutMapping("/{id}")
    public ExpenseResponse updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return expenseService.updateExpense(id, request, currentUserId);
    }

    @GetMapping("/{id}")
    public ExpenseResponse getExpenseById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return expenseService.getExpenseById(id, currentUserId);
    }

    // used by balance-service and frontend
    @GetMapping("/group/{groupId}")
    public List<ExpenseResponse> getExpensesByGroup(
            @PathVariable Long groupId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return expenseService.getExpensesByGroup(groupId, currentUserId);
    }

    @DeleteMapping("/{id}")
    public String deleteExpense(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        expenseService.deleteExpense(id, currentUserId);
        return "Expense deleted";
    }
}
