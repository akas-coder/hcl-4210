package com.akash.splitify.balance_service.controller;

import com.akash.splitify.balance_service.dto.DebtResponse;
import com.akash.splitify.balance_service.dto.UserBalance;
import com.akash.splitify.balance_service.service.BalanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/balances")
public class BalanceController {

    @Autowired
    private BalanceService balanceService;

    @GetMapping("/group/{groupId}")
    public List<UserBalance> getGroupBalances(@PathVariable Long groupId) {
        return balanceService.getGroupBalances(groupId);
    }

    @GetMapping("/group/{groupId}/simplified")
    public List<DebtResponse> getSimplifiedDebts(@PathVariable Long groupId) {
        return balanceService.getSimplifiedDebts(groupId);
    }

    @GetMapping("/group/{groupId}/user/{userId}")
    public UserBalance getUserBalance(@PathVariable Long groupId, @PathVariable Long userId) {
        return balanceService.getUserBalance(groupId, userId);
    }
}