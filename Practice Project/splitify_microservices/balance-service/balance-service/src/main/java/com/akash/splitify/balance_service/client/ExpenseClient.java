package com.akash.splitify.balance_service.client;

import com.akash.splitify.balance_service.dto.ExpenseResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "expense-service")
public interface ExpenseClient {

    @GetMapping("/api/expenses/group/{groupId}")
    List<ExpenseResponse> getExpensesByGroup(@PathVariable("groupId") Long groupId);
}