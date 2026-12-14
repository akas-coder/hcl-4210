package com.akash.splitify.balance_service.service;

import com.akash.splitify.balance_service.client.ExpenseClient;
import com.akash.splitify.balance_service.client.SettlementClient;
import com.akash.splitify.balance_service.dto.DebtResponse;
import com.akash.splitify.balance_service.dto.ExpenseResponse;
import com.akash.splitify.balance_service.dto.SettlementResponse;
import com.akash.splitify.balance_service.dto.SplitResponse;
import com.akash.splitify.balance_service.dto.UserBalance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class BalanceService {

    @Autowired
    private ExpenseClient expenseClient;

    @Autowired
    private SettlementClient settlementClient;

    // net balance + paid/owed/expenseCount of every person in the group
    public List<UserBalance> getGroupBalances(Long groupId) {
        return new ArrayList<>(calculateDetailedBalances(groupId).values());
    }

    // net balance of one person
    public UserBalance getUserBalance(Long groupId, Long userId) {
        Map<Long, UserBalance> details = calculateDetailedBalances(groupId);
        UserBalance balance = details.get(userId);
        if (balance == null) {
            return new UserBalance(userId, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0);
        }
        return balance;
    }

    // the fewest payments that settle the whole group
    public List<DebtResponse> getSimplifiedDebts(Long groupId) {
        Map<Long, UserBalance> details = calculateDetailedBalances(groupId);

        // creditors: others owe them | debtors: they owe others (stored as positive amounts)
        List<UserBalance> creditors = new ArrayList<>();
        List<UserBalance> debtors = new ArrayList<>();

        for (UserBalance entry : details.values()) {
            int sign = entry.getNetAmount().compareTo(BigDecimal.ZERO);
            if (sign > 0) {
                creditors.add(new UserBalance(entry.getUserId(), entry.getNetAmount()));
            } else if (sign < 0) {
                debtors.add(new UserBalance(entry.getUserId(), entry.getNetAmount().negate()));
            }
        }

        List<DebtResponse> result = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            UserBalance creditor = findLargest(creditors);
            UserBalance debtor = findLargest(debtors);

            BigDecimal amount = creditor.getNetAmount().min(debtor.getNetAmount());
            result.add(new DebtResponse(debtor.getUserId(), creditor.getUserId(), amount));

            creditor.setNetAmount(creditor.getNetAmount().subtract(amount));
            debtor.setNetAmount(debtor.getNetAmount().subtract(amount));

            if (creditor.getNetAmount().compareTo(BigDecimal.ZERO) == 0) {
                creditors.remove(creditor);
            }
            if (debtor.getNetAmount().compareTo(BigDecimal.ZERO) == 0) {
                debtors.remove(debtor);
            }
        }
        return result;
    }

    private Map<Long, UserBalance> calculateDetailedBalances(Long groupId) {
        Map<Long, UserBalance> map = new TreeMap<>();

        List<ExpenseResponse> expenses = expenseClient.getExpensesByGroup(groupId);
        for (ExpenseResponse expense : expenses) {
            Set<Long> participantsInExpense = new HashSet<>();

            UserBalance payer = getOrCreate(map, expense.getPaidBy());
            payer.setTotalPaid(payer.getTotalPaid().add(expense.getTotalAmount()));
            payer.setNetAmount(payer.getNetAmount().add(expense.getTotalAmount()));
            participantsInExpense.add(expense.getPaidBy());

            if (expense.getSplits() != null) {
                for (SplitResponse split : expense.getSplits()) {
                    UserBalance participant = getOrCreate(map, split.getUserId());
                    participant.setTotalOwed(participant.getTotalOwed().add(split.getAmount()));
                    participant.setNetAmount(participant.getNetAmount().subtract(split.getAmount()));
                    participantsInExpense.add(split.getUserId());
                }
            }

            for (Long uid : participantsInExpense) {
                UserBalance ub = getOrCreate(map, uid);
                ub.setExpenseCount(ub.getExpenseCount() + 1);
            }
        }

        List<SettlementResponse> settlements = settlementClient.getSettlementsByGroup(groupId);
        for (SettlementResponse settlement : settlements) {
            UserBalance payer = getOrCreate(map, settlement.getPaidBy());
            payer.setNetAmount(payer.getNetAmount().add(settlement.getAmount()));

            UserBalance receiver = getOrCreate(map, settlement.getPaidTo());
            receiver.setNetAmount(receiver.getNetAmount().subtract(settlement.getAmount()));
        }

        return map;
    }

    private UserBalance getOrCreate(Map<Long, UserBalance> map, Long userId) {
        return map.computeIfAbsent(userId,
                id -> new UserBalance(id, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0));
    }

    private UserBalance findLargest(List<UserBalance> list) {
        UserBalance largest = list.get(0);
        for (UserBalance item : list) {
            if (item.getNetAmount().compareTo(largest.getNetAmount()) > 0) {
                largest = item;
            }
        }
        return largest;
    }
}
