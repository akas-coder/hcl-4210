package com.akash.splitify.expense_service.service;

import com.akash.splitify.expense_service.client.GroupClient;
import com.akash.splitify.expense_service.dto.ExpenseRequest;
import com.akash.splitify.expense_service.dto.ExpenseResponse;
import com.akash.splitify.expense_service.dto.SplitRequest;
import com.akash.splitify.expense_service.dto.SplitResponse;
import com.akash.splitify.expense_service.entity.Expense;
import com.akash.splitify.expense_service.entity.ExpenseSplit;
import com.akash.splitify.expense_service.enums.SplitType;
import com.akash.splitify.expense_service.exception.ResourceNotFoundException;
import com.akash.splitify.expense_service.repository.ExpenseRepository;
import com.akash.splitify.expense_service.repository.ExpenseSplitRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseSplitRepository expenseSplitRepository;

    @Autowired
    private GroupClient groupClient;

    public ExpenseResponse createExpense(ExpenseRequest request) {
        Long groupId = request.getGroupId();

        // 1. the payer must be a member of the group
        if (!isMember(groupId, request.getPaidBy())) {
            throw new RuntimeException("Payer " + request.getPaidBy() + " is not a member of group " + groupId);
        }

        // 2. every participant must be a member, and appear only once
        List<Long> seen = new ArrayList<>();
        for (SplitRequest split : request.getSplits()) {
            if (seen.contains(split.getUserId())) {
                throw new RuntimeException("User " + split.getUserId() + " appears more than once in splits");
            }
            seen.add(split.getUserId());

            if (!isMember(groupId, split.getUserId())) {
                throw new RuntimeException("User " + split.getUserId() + " is not a member of group " + groupId);
            }
        }

        // 3. work out how much each participant owes
        List<BigDecimal> amounts = calculateAmounts(request);

        // 4. save the expense, then one split row per participant
        Expense expense = new Expense();
        expense.setGroupId(groupId);
        expense.setPaidBy(request.getPaidBy());
        expense.setDescription(request.getDescription());
        expense.setTotalAmount(request.getTotalAmount().setScale(2, RoundingMode.DOWN));
        expense.setSplitType(request.getSplitType());
        expense.setCreatedAt(LocalDateTime.now());
        Expense saved = expenseRepository.save(expense);

        List<ExpenseSplit> savedSplits = new ArrayList<>();
        for (int i = 0; i < request.getSplits().size(); i++) {
            ExpenseSplit split = new ExpenseSplit();
            split.setExpenseId(saved.getId());
            split.setUserId(request.getSplits().get(i).getUserId());
            split.setAmount(amounts.get(i));
            savedSplits.add(expenseSplitRepository.save(split));
        }

        return toResponse(saved, savedSplits);
    }

    public ExpenseResponse getExpenseById(Long id) {
        Expense expense = findExpense(id);
        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(id);
        return toResponse(expense, splits);
    }

    public List<ExpenseResponse> getExpensesByGroup(Long groupId) {
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);
        List<ExpenseResponse> result = new ArrayList<>();

        for (Expense expense : expenses) {
            List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(expense.getId());
            result.add(toResponse(expense, splits));
        }
        return result;
    }

    public void deleteExpense(Long id) {
        Expense expense = findExpense(id);
        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(id);
        expenseSplitRepository.deleteAll(splits);
        expenseRepository.delete(expense);
    }

    // returns one amount per participant, in the same order as request.getSplits()
    private List<BigDecimal> calculateAmounts(ExpenseRequest request) {
        BigDecimal total = request.getTotalAmount().setScale(2, RoundingMode.DOWN);
        List<SplitRequest> splits = request.getSplits();
        int count = splits.size();
        List<BigDecimal> amounts = new ArrayList<>();

        if (request.getSplitType() == SplitType.EQUAL) {
            BigDecimal share = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
            for (int i = 0; i < count; i++) {
                amounts.add(share);
            }

        } else if (request.getSplitType() == SplitType.EXACT) {
            BigDecimal sum = BigDecimal.ZERO;
            for (SplitRequest split : splits) {
                checkValue(split);
                BigDecimal amount = split.getValue().setScale(2, RoundingMode.DOWN);
                amounts.add(amount);
                sum = sum.add(amount);
            }
            if (sum.compareTo(total) != 0) {
                throw new RuntimeException("Exact amounts must add up to the total amount");
            }
            return amounts;

        } else {
            // PERCENTAGE
            BigDecimal percentSum = BigDecimal.ZERO;
            for (SplitRequest split : splits) {
                checkValue(split);
                percentSum = percentSum.add(split.getValue());
                BigDecimal amount = total.multiply(split.getValue())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN);
                amounts.add(amount);
            }
            if (percentSum.compareTo(BigDecimal.valueOf(100)) != 0) {
                throw new RuntimeException("Percentages must add up to 100");
            }
        }

        // EQUAL and PERCENTAGE are rounded down, so give the leftover paise to the first person
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal amount : amounts) {
            sum = sum.add(amount);
        }
        BigDecimal leftover = total.subtract(sum);
        amounts.set(0, amounts.get(0).add(leftover));

        return amounts;
    }

    private void checkValue(SplitRequest split) {
        if (split.getValue() == null || split.getValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Each participant needs a value greater than 0");
        }
    }

    // asks group-service; a 404 from it means the group does not exist
    private boolean isMember(Long groupId, Long userId) {
        try {
            return groupClient.isMember(groupId, userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Group not found with id " + groupId);
        }
    }

    private Expense findExpense(Long id) {
        Expense expense = expenseRepository.findById(id).orElse(null);
        if (expense == null) {
            throw new ResourceNotFoundException("Expense not found with id " + id);
        }
        return expense;
    }

    private ExpenseResponse toResponse(Expense expense, List<ExpenseSplit> splits) {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(expense.getId());
        response.setGroupId(expense.getGroupId());
        response.setPaidBy(expense.getPaidBy());
        response.setDescription(expense.getDescription());
        response.setTotalAmount(expense.getTotalAmount());
        response.setSplitType(expense.getSplitType());
        response.setCreatedAt(expense.getCreatedAt());

        List<SplitResponse> splitResponses = new ArrayList<>();
        for (ExpenseSplit split : splits) {
            splitResponses.add(new SplitResponse(split.getUserId(), split.getAmount()));
        }
        response.setSplits(splitResponses);
        return response;
    }
}