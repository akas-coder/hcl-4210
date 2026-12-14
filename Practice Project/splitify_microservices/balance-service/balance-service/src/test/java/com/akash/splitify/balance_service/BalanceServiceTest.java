package com.akash.splitify.balance_service;

import com.akash.splitify.balance_service.client.ExpenseClient;
import com.akash.splitify.balance_service.client.SettlementClient;
import com.akash.splitify.balance_service.dto.DebtResponse;
import com.akash.splitify.balance_service.dto.ExpenseResponse;
import com.akash.splitify.balance_service.dto.SettlementResponse;
import com.akash.splitify.balance_service.dto.SplitResponse;
import com.akash.splitify.balance_service.dto.UserBalance;
import com.akash.splitify.balance_service.service.BalanceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    @Mock
    private ExpenseClient expenseClient;

    @Mock
    private SettlementClient settlementClient;

    @InjectMocks
    private BalanceService balanceService;

    private SplitResponse split(Long userId, String amount) {
        SplitResponse s = new SplitResponse();
        s.setUserId(userId);
        s.setAmount(new BigDecimal(amount));
        return s;
    }

    @Test
    void calculatesMultiUserBalancesAndSimplifiedDebtsCorrectly() {
        // Goa Trip: Akash (1) pays 3000 Hotel; Rahul (2) pays 1500 Food; Amit (3) pays 900 Travel
        // Total = 5400 -> 1800 each
        // Net: Akash +1200, Rahul -300, Amit -900
        ExpenseResponse hotel = new ExpenseResponse();
        hotel.setPaidBy(1L);
        hotel.setTotalAmount(new BigDecimal("3000.00"));
        hotel.setSplits(List.of(
                split(1L, "1000.00"),
                split(2L, "1000.00"),
                split(3L, "1000.00")
        ));

        ExpenseResponse food = new ExpenseResponse();
        food.setPaidBy(2L);
        food.setTotalAmount(new BigDecimal("1500.00"));
        food.setSplits(List.of(
                split(1L, "500.00"),
                split(2L, "500.00"),
                split(3L, "500.00")
        ));

        ExpenseResponse travel = new ExpenseResponse();
        travel.setPaidBy(3L);
        travel.setTotalAmount(new BigDecimal("900.00"));
        travel.setSplits(List.of(
                split(1L, "300.00"),
                split(2L, "300.00"),
                split(3L, "300.00")
        ));

        when(expenseClient.getExpensesByGroup(1L)).thenReturn(List.of(hotel, food, travel));
        when(settlementClient.getSettlementsByGroup(1L)).thenReturn(List.of());

        List<UserBalance> balances = balanceService.getGroupBalances(1L);
        assertEquals(3, balances.size());

        UserBalance akash = balanceService.getUserBalance(1L, 1L);
        assertEquals(new BigDecimal("3000.00"), akash.getTotalPaid());
        assertEquals(new BigDecimal("1800.00"), akash.getTotalOwed());
        assertEquals(new BigDecimal("1200.00"), akash.getNetAmount());
        assertEquals(3, akash.getExpenseCount());

        List<DebtResponse> debts = balanceService.getSimplifiedDebts(1L);
        assertEquals(2, debts.size());
    }

    @Test
    void settlementsClearOutstandingBalances() {
        ExpenseResponse hotel = new ExpenseResponse();
        hotel.setPaidBy(1L);
        hotel.setTotalAmount(new BigDecimal("2000.00"));
        hotel.setSplits(List.of(
                split(1L, "1000.00"),
                split(2L, "1000.00")
        ));

        SettlementResponse settle = new SettlementResponse();
        settle.setPaidBy(2L);
        settle.setPaidTo(1L);
        settle.setAmount(new BigDecimal("1000.00"));

        when(expenseClient.getExpensesByGroup(1L)).thenReturn(List.of(hotel));
        when(settlementClient.getSettlementsByGroup(1L)).thenReturn(List.of(settle));

        List<DebtResponse> debts = balanceService.getSimplifiedDebts(1L);
        assertTrue(debts.isEmpty());
    }
}
