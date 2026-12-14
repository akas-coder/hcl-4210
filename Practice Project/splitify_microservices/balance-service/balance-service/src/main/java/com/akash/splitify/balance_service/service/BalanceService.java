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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class BalanceService {

    @Autowired
    private ExpenseClient expenseClient;

    @Autowired
    private SettlementClient settlementClient;

    // net balance of every person in the group
    public List<UserBalance> getGroupBalances(Long groupId) {
        Map<Long, BigDecimal> net = calculateNetBalances(groupId);

        List<UserBalance> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : net.entrySet()) {
            result.add(new UserBalance(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    // net balance of one person
    public UserBalance getUserBalance(Long groupId, Long userId) {
        Map<Long, BigDecimal> net = calculateNetBalances(groupId);

        BigDecimal amount = net.get(userId);
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        return new UserBalance(userId, amount);
    }

    // the fewest payments that settle the whole group
    public List<DebtResponse> getSimplifiedDebts(Long groupId) {
        Map<Long, BigDecimal> net = calculateNetBalances(groupId);

        // creditors: others owe them | debtors: they owe others (stored as positive amounts)
        List<UserBalance> creditors = new ArrayList<>();
        List<UserBalance> debtors = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : net.entrySet()) {
            int sign = entry.getValue().compareTo(BigDecimal.ZERO);
            if (sign > 0) {
                creditors.add(new UserBalance(entry.getKey(), entry.getValue()));
            } else if (sign < 0) {
                debtors.add(new UserBalance(entry.getKey(), entry.getValue().negate()));
            }
        }

        List<DebtResponse> result = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            UserBalance creditor = findLargest(creditors);
            UserBalance debtor = findLargest(debtors);

            // the debtor pays the smaller of the two amounts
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

    // asks expense-service and settlement-service, then adds everything up
    private Map<Long, BigDecimal> calculateNetBalances(Long groupId) {
        Map<Long, BigDecimal> net = new TreeMap<>();

        List<ExpenseResponse> expenses = expenseClient.getExpensesByGroup(groupId);
        for (ExpenseResponse expense : expenses) {
            // the payer paid the whole amount
            addToBalance(net, expense.getPaidBy(), expense.getTotalAmount());

            // every participant owes their share
            for (SplitResponse split : expense.getSplits()) {
                addToBalance(net, split.getUserId(), split.getAmount().negate());
            }
        }

        List<SettlementResponse> settlements = settlementClient.getSettlementsByGroup(groupId);
        for (SettlementResponse settlement : settlements) {
            // the payer owes less, the receiver is owed less
            addToBalance(net, settlement.getPaidBy(), settlement.getAmount());
            addToBalance(net, settlement.getPaidTo(), settlement.getAmount().negate());
        }

        return net;
    }

    private void addToBalance(Map<Long, BigDecimal> net, Long userId, BigDecimal amount) {
        BigDecimal current = net.get(userId);
        if (current == null) {
            current = BigDecimal.ZERO;
        }
        net.put(userId, current.add(amount));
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