package com.akash.splitify.expense_service;

import com.akash.splitify.expense_service.client.GroupClient;
import com.akash.splitify.expense_service.client.NotificationClient;
import com.akash.splitify.expense_service.client.UserClient;
import com.akash.splitify.expense_service.dto.ExpenseRequest;
import com.akash.splitify.expense_service.dto.ExpenseResponse;
import com.akash.splitify.expense_service.dto.GroupDto;
import com.akash.splitify.expense_service.dto.SplitRequest;
import com.akash.splitify.expense_service.dto.UserDto;
import com.akash.splitify.expense_service.entity.Expense;
import com.akash.splitify.expense_service.entity.ExpenseSplit;
import com.akash.splitify.expense_service.enums.SplitType;
import com.akash.splitify.expense_service.repository.ExpenseRepository;
import com.akash.splitify.expense_service.repository.ExpenseSplitRepository;
import com.akash.splitify.expense_service.service.ExpenseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private ExpenseSplitRepository expenseSplitRepository;
    @Mock
    private GroupClient groupClient;
    @Mock
    private UserClient userClient;
    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private ExpenseService expenseService;

    private SplitRequest split(Long userId, String val) {
        SplitRequest s = new SplitRequest();
        s.setUserId(userId);
        s.setValue(val != null ? new BigDecimal(val) : null);
        return s;
    }

    @Test
    void equalSplitHandlesRemainderPaise() {
        ExpenseRequest req = new ExpenseRequest();
        req.setTotalAmount(new BigDecimal("100.00"));
        req.setSplitType(SplitType.EQUAL);
        req.setSplits(List.of(split(1L, null), split(2L, null), split(3L, null)));

        List<BigDecimal> amounts = expenseService.calculateAmounts(req);
        assertEquals(new BigDecimal("33.34"), amounts.get(0));
        assertEquals(new BigDecimal("33.33"), amounts.get(1));
        assertEquals(new BigDecimal("33.33"), amounts.get(2));
    }

    @Test
    void exactSplitValidatesTotal() {
        ExpenseRequest req = new ExpenseRequest();
        req.setTotalAmount(new BigDecimal("1000.00"));
        req.setSplitType(SplitType.EXACT);
        req.setSplits(List.of(split(1L, "600.00"), split(2L, "300.00")));

        assertThrows(RuntimeException.class, () -> expenseService.calculateAmounts(req));
    }

    @Test
    void percentageSplitCalculatesCorrectly() {
        ExpenseRequest req = new ExpenseRequest();
        req.setTotalAmount(new BigDecimal("2000.00"));
        req.setSplitType(SplitType.PERCENTAGE);
        req.setSplits(List.of(split(1L, "50"), split(2L, "30"), split(3L, "20")));

        List<BigDecimal> amounts = expenseService.calculateAmounts(req);
        assertEquals(new BigDecimal("1000.00"), amounts.get(0));
        assertEquals(new BigDecimal("600.00"), amounts.get(1));
        assertEquals(new BigDecimal("400.00"), amounts.get(2));
    }

    @Test
    void sharesSplitCalculatesProportionally() {
        ExpenseRequest req = new ExpenseRequest();
        req.setTotalAmount(new BigDecimal("1000.00"));
        req.setSplitType(SplitType.SHARES);
        req.setSplits(List.of(split(1L, "2"), split(2L, "1"), split(3L, "1")));

        List<BigDecimal> amounts = expenseService.calculateAmounts(req);
        assertEquals(new BigDecimal("500.00"), amounts.get(0));
        assertEquals(new BigDecimal("250.00"), amounts.get(1));
        assertEquals(new BigDecimal("250.00"), amounts.get(2));
    }

    @Test
    void createExpenseRejectsNonMember() {
        when(groupClient.isMember(10L, 99L)).thenReturn(false);

        ExpenseRequest req = new ExpenseRequest();
        req.setGroupId(10L);
        req.setPaidBy(99L);
        req.setDescription("Hotel");
        req.setTotalAmount(new BigDecimal("3000.00"));
        req.setSplitType(SplitType.EQUAL);
        req.setSplits(List.of(split(1L, null)));

        assertThrows(RuntimeException.class, () -> expenseService.createExpense(req, 99L));
    }

    @Test
    void createExpenseNotifiesOtherParticipantsOnly() {
        when(groupClient.isMember(10L, 1L)).thenReturn(true);
        when(groupClient.isMember(10L, 2L)).thenReturn(true);
        when(groupClient.isMember(10L, 3L)).thenReturn(true);

        GroupDto groupDto = new GroupDto();
        groupDto.setId(10L);
        groupDto.setName("Goa Trip");
        when(groupClient.getGroupById(10L)).thenReturn(groupDto);

        UserDto akash = new UserDto();
        akash.setId(1L); akash.setName("Akash"); akash.setEmail("akash@example.com");
        UserDto rahul = new UserDto();
        rahul.setId(2L); rahul.setName("Rahul"); rahul.setEmail("rahul@example.com");
        UserDto amit = new UserDto();
        amit.setId(3L); amit.setName("Amit"); amit.setEmail("amit@example.com");

        when(userClient.getUserById(1L)).thenReturn(akash);
        when(userClient.getUserById(2L)).thenReturn(rahul);
        when(userClient.getUserById(3L)).thenReturn(amit);

        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> {
            Expense e = inv.getArgument(0);
            e.setId(55L);
            return e;
        });
        when(expenseSplitRepository.save(any(ExpenseSplit.class))).thenAnswer(inv -> inv.getArgument(0));

        ExpenseRequest req = new ExpenseRequest();
        req.setGroupId(10L);
        req.setPaidBy(1L);
        req.setDescription("Hotel");
        req.setCategory("Travel");
        req.setNotes("2 nights stay");
        req.setFrontendUrl("http://192.168.1.50:5173/");
        req.setTotalAmount(new BigDecimal("3000.00"));
        req.setSplitType(SplitType.EQUAL);
        req.setSplits(List.of(split(1L, null), split(2L, null), split(3L, null)));

        ExpenseResponse res = expenseService.createExpense(req, 1L);
        assertEquals(55L, res.getId());
        // Should notify Rahul (2) and Amit (3), NOT Akash (1)
        verify(notificationClient, times(2)).send(argThat(n ->
                n.getEmailSubject().contains("Hotel")
                        && n.getEmailBody().contains("Expense: Hotel")
                        && n.getEmailBody().contains("Category: Travel")
                        && n.getEmailBody().contains("Notes: 2 nights stay")
                        && n.getEmailBody().contains("http://192.168.1.50:5173/groups/10")
        ));
    }

    @Test
    void deleteExpenseRejectsUnauthorizedUser() {
        Expense e = new Expense();
        e.setId(55L);
        e.setGroupId(10L);
        e.setPaidBy(1L);
        e.setCreatedBy(1L);

        when(expenseRepository.findById(55L)).thenReturn(Optional.of(e));
        when(groupClient.isMember(10L, 2L)).thenReturn(true);

        assertThrows(RuntimeException.class, () -> expenseService.deleteExpense(55L, 2L));
    }
}
