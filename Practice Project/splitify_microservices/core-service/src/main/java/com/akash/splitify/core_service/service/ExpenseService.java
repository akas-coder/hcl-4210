package com.akash.splitify.core_service.service;

import com.akash.splitify.core_service.client.NotificationClient;
import com.akash.splitify.core_service.dto.ExpenseRequest;
import com.akash.splitify.core_service.dto.ExpenseResponse;
import com.akash.splitify.core_service.dto.SendNotificationRequest;
import com.akash.splitify.core_service.dto.SplitRequest;
import com.akash.splitify.core_service.dto.SplitResponse;
import com.akash.splitify.core_service.entity.Expense;
import com.akash.splitify.core_service.entity.ExpenseSplit;
import com.akash.splitify.core_service.entity.SplitGroup;
import com.akash.splitify.core_service.entity.User;
import com.akash.splitify.core_service.enums.SplitType;
import com.akash.splitify.core_service.exception.ResourceNotFoundException;
import com.akash.splitify.core_service.repository.ExpenseRepository;
import com.akash.splitify.core_service.repository.ExpenseSplitRepository;
import com.akash.splitify.core_service.repository.GroupMemberRepository;
import com.akash.splitify.core_service.repository.GroupRepository;
import com.akash.splitify.core_service.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExpenseService {

    private static final Logger log = LoggerFactory.getLogger(ExpenseService.class);

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseSplitRepository expenseSplitRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationClient notificationClient;

    @Value("${splitify.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request, Long authenticatedUserId) {
        Long groupId = request.getGroupId();

        if (authenticatedUserId != null && !isMember(groupId, authenticatedUserId)) {
            throw new RuntimeException("You are not a member of group " + groupId);
        }

        validateParticipants(groupId, request.getPaidBy(), request.getSplits());
        List<BigDecimal> amounts = calculateAmounts(request);

        Long creatorId = authenticatedUserId != null ? authenticatedUserId : request.getPaidBy();
        LocalDateTime now = LocalDateTime.now();

        Expense expense = new Expense();
        expense.setGroupId(groupId);
        expense.setPaidBy(request.getPaidBy());
        expense.setCreatedBy(creatorId);
        expense.setDescription(request.getDescription());
        expense.setCategory(request.getCategory() != null && !request.getCategory().isBlank() ? request.getCategory() : "General");
        expense.setNotes(request.getNotes());
        expense.setReceiptImage(request.getReceiptImage());
        expense.setExpenseDate(request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now());
        expense.setTotalAmount(request.getTotalAmount().setScale(2, RoundingMode.DOWN));
        expense.setSplitType(request.getSplitType());
        expense.setCreatedAt(now);
        expense.setUpdatedAt(now);
        Expense saved = expenseRepository.save(expense);

        List<ExpenseSplit> savedSplits = saveSplits(saved.getId(), request.getSplits(), amounts);
        notifyParticipants(saved, savedSplits, creatorId, "EXPENSE_ADDED", "added", resolveFrontendUrl(request.getFrontendUrl()));

        return toResponse(saved, savedSplits);
    }

    @Transactional
    public ExpenseResponse updateExpense(Long id, ExpenseRequest request, Long authenticatedUserId) {
        Expense expense = findExpense(id);
        if (expense.isDeleted()) {
            throw new RuntimeException("Cannot update a deleted expense");
        }
        Long groupId = expense.getGroupId();

        if (!groupId.equals(request.getGroupId())) {
            throw new RuntimeException("Cannot move an expense to another group");
        }
        if (authenticatedUserId != null) {
            if (!isMember(groupId, authenticatedUserId)) {
                throw new RuntimeException("You are not a member of group " + groupId);
            }
            if (expense.getCreatedBy() != null
                    && !expense.getCreatedBy().equals(authenticatedUserId)
                    && !expense.getPaidBy().equals(authenticatedUserId)) {
                throw new RuntimeException("Only the expense creator or payer can edit this expense");
            }
        }

        validateParticipants(groupId, request.getPaidBy(), request.getSplits());
        List<BigDecimal> amounts = calculateAmounts(request);

        expense.setPaidBy(request.getPaidBy());
        expense.setDescription(request.getDescription());
        expense.setCategory(request.getCategory() != null && !request.getCategory().isBlank() ? request.getCategory() : "General");
        expense.setNotes(request.getNotes());
        expense.setReceiptImage(request.getReceiptImage());
        if (request.getExpenseDate() != null) {
            expense.setExpenseDate(request.getExpenseDate());
        }
        expense.setTotalAmount(request.getTotalAmount().setScale(2, RoundingMode.DOWN));
        expense.setSplitType(request.getSplitType());
        expense.setUpdatedAt(LocalDateTime.now());
        Expense saved = expenseRepository.save(expense);

        List<ExpenseSplit> oldSplits = expenseSplitRepository.findByExpenseId(id);
        expenseSplitRepository.deleteAll(oldSplits);

        List<ExpenseSplit> savedSplits = saveSplits(saved.getId(), request.getSplits(), amounts);
        Long actorId = authenticatedUserId != null ? authenticatedUserId : request.getPaidBy();
        notifyParticipants(saved, savedSplits, actorId, "EXPENSE_UPDATED", "updated", resolveFrontendUrl(request.getFrontendUrl()));

        return toResponse(saved, savedSplits);
    }

    public ExpenseResponse getExpenseById(Long id, Long authenticatedUserId) {
        Expense expense = findExpense(id);
        if (authenticatedUserId != null && !isMember(expense.getGroupId(), authenticatedUserId)) {
            throw new RuntimeException("You are not authorized to view this expense");
        }
        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(id);
        return toResponse(expense, splits);
    }

    public List<ExpenseResponse> getExpensesByGroup(Long groupId, Long authenticatedUserId) {
        if (authenticatedUserId != null && !isMember(groupId, authenticatedUserId)) {
            throw new RuntimeException("You are not authorized to view expenses for group " + groupId);
        }
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);
        List<ExpenseResponse> result = new ArrayList<>();

        for (Expense expense : expenses) {
            List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(expense.getId());
            result.add(toResponse(expense, splits));
        }
        return result;
    }

    @Transactional
    public void deleteExpense(Long id, Long authenticatedUserId) {
        Expense expense = findExpense(id);
        if (authenticatedUserId != null) {
            if (!isMember(expense.getGroupId(), authenticatedUserId)) {
                throw new RuntimeException("You are not a member of group " + expense.getGroupId());
            }
            if (expense.getCreatedBy() != null
                    && !expense.getCreatedBy().equals(authenticatedUserId)
                    && !expense.getPaidBy().equals(authenticatedUserId)) {
                throw new RuntimeException("Only the expense creator or payer can delete this expense");
            }
        }
        if (expense.isDeleted()) {
            throw new RuntimeException("This expense is already deleted");
        }
        List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseId(id);
        Long actorId = authenticatedUserId != null ? authenticatedUserId : expense.getPaidBy();
        LocalDateTime now = LocalDateTime.now();
        expense.setDeleted(true);
        expense.setDeletedBy(actorId);
        expense.setDeletedAt(now);
        expense.setUpdatedAt(now);
        Expense saved = expenseRepository.save(expense);
        notifyParticipants(saved, splits, actorId, "EXPENSE_DELETED", "deleted", resolveFrontendUrl(null));
    }

    private void validateParticipants(Long groupId, Long paidBy, List<SplitRequest> splits) {
        if (!isMember(groupId, paidBy)) {
            throw new RuntimeException("Payer " + paidBy + " is not a member of group " + groupId);
        }
        List<Long> seen = new ArrayList<>();
        for (SplitRequest split : splits) {
            if (seen.contains(split.getUserId())) {
                throw new RuntimeException("User " + split.getUserId() + " appears more than once in splits");
            }
            seen.add(split.getUserId());

            if (!isMember(groupId, split.getUserId())) {
                throw new RuntimeException("User " + split.getUserId() + " is not a member of group " + groupId);
            }
        }
    }

    private List<ExpenseSplit> saveSplits(Long expenseId, List<SplitRequest> requests, List<BigDecimal> amounts) {
        List<ExpenseSplit> savedSplits = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            ExpenseSplit split = new ExpenseSplit();
            split.setExpenseId(expenseId);
            split.setUserId(requests.get(i).getUserId());
            split.setAmount(amounts.get(i));
            savedSplits.add(expenseSplitRepository.save(split));
        }
        return savedSplits;
    }

    // returns one amount per participant, in the same order as request.getSplits()
    public List<BigDecimal> calculateAmounts(ExpenseRequest request) {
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

        } else if (request.getSplitType() == SplitType.PERCENTAGE) {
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

        } else {
            // SHARES: proportional to each participant's share count
            BigDecimal totalShares = BigDecimal.ZERO;
            for (SplitRequest split : splits) {
                checkValue(split);
                totalShares = totalShares.add(split.getValue());
            }
            if (totalShares.compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Total shares must be greater than 0");
            }
            for (SplitRequest split : splits) {
                BigDecimal amount = total.multiply(split.getValue())
                        .divide(totalShares, 2, RoundingMode.DOWN);
                amounts.add(amount);
            }
        }

        // EQUAL, PERCENTAGE, and SHARES are rounded down, so give leftover paise to the first person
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

    private String resolveFrontendUrl(String requestedFrontendUrl) {
        if (requestedFrontendUrl != null && !requestedFrontendUrl.isBlank()) {
            String trimmed = requestedFrontendUrl.trim();
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return trimmed.replaceAll("/+$", "");
            }
        }
        if (frontendUrl != null && !frontendUrl.isBlank()) {
            return frontendUrl.trim().replaceAll("/+$", "");
        }
        return "http://localhost:5173";
    }

    private void notifyParticipants(Expense expense, List<ExpenseSplit> splits, Long actorId, String type, String verb, String resolvedFrontendUrl) {
        try {
            SplitGroup group = safeGetGroup(expense.getGroupId());
            String groupName = group != null && group.getName() != null ? group.getName() : "Group #" + expense.getGroupId();
            User payer = safeGetUser(expense.getPaidBy());
            User actor = safeGetUser(actorId);
            String payerName = payer != null ? payer.getName() : "User #" + expense.getPaidBy();
            String actorName = actor != null ? actor.getName() : payerName;
            String link = resolvedFrontendUrl + "/groups/" + expense.getGroupId();

            StringBuilder details = new StringBuilder();
            details.append("Expense: ").append(expense.getDescription()).append("\n");
            if (expense.getCategory() != null && !expense.getCategory().isBlank()) {
                details.append("Category: ").append(expense.getCategory()).append("\n");
            }
            if (expense.getNotes() != null && !expense.getNotes().isBlank()) {
                details.append("Notes: ").append(expense.getNotes()).append("\n");
            }
            details.append("Total Amount: â‚¹").append(expense.getTotalAmount()).append("\n");
            details.append("Paid By: ").append(payerName).append("\n");

            for (ExpenseSplit split : splits) {
                if (split.getUserId().equals(actorId)) {
                    continue;
                }
                try {
                    User recipient = safeGetUser(split.getUserId());
                    if (recipient == null) {
                        log.warn("Skipping notification for userId {} on expense {}: user lookup failed", split.getUserId(), expense.getId());
                        continue;
                    }

                    SendNotificationRequest req = new SendNotificationRequest();
                    req.setUserId(recipient.getId());
                    req.setRecipientEmail(recipient.getEmail());
                    req.setType(type);
                    req.setTitle("Expense " + verb + " in " + groupName + ": " + expense.getDescription());
                    req.setMessage(actorName + " " + verb + " \"" + expense.getDescription() + "\" (â‚¹"
                            + expense.getTotalAmount() + "). Paid by " + payerName + ". Your share: â‚¹" + split.getAmount() + ".");
                    req.setEmailSubject("Expense " + verb + " â€“ " + groupName + ": " + expense.getDescription());
                    req.setEmailBody(
                            "Hello " + recipient.getName() + ",\n\n" +
                            actorName + " " + verb + " an expense in your group " + groupName + ".\n\n" +
                            details +
                            "Your Share: â‚¹" + split.getAmount() + "\n" +
                            "Date: " + expense.getExpenseDate() + "\n\n" +
                            "View in Splitify: " + link
                    );
                    req.setGroupId(expense.getGroupId());
                    req.setExpenseId(expense.getId());
                    req.setSendEmail(true);
                    req.setDedupeKey(type + "-" + expense.getId() + "-" + recipient.getId() + "-" + expense.getUpdatedAt());
                    notificationClient.send(req);
                } catch (Exception ex) {
                    log.warn("Failed to send expense notification for expense {} to user {}: {}",
                            expense.getId(), split.getUserId(), ex.getMessage());
                }
            }
        } catch (Exception ex) {
            log.warn("Failed to send expense notifications for expense {}: {}", expense.getId(), ex.getMessage());
        }
    }

    private SplitGroup safeGetGroup(Long groupId) {
        return groupRepository.findById(groupId).orElse(null);
    }

    private User safeGetUser(Long userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).orElse(null);
    }

    private boolean isMember(Long groupId, Long userId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResourceNotFoundException("Group not found with id " + groupId);
        }
        return groupMemberRepository.existsByGroupIdAndUserId(groupId, userId);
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
        response.setCreatedBy(expense.getCreatedBy());
        response.setDescription(expense.getDescription());
        response.setCategory(expense.getCategory());
        response.setNotes(expense.getNotes());
        response.setReceiptImage(expense.getReceiptImage());
        response.setExpenseDate(expense.getExpenseDate());
        response.setTotalAmount(expense.getTotalAmount());
        response.setSplitType(expense.getSplitType());
        response.setDeleted(expense.isDeleted());
        response.setDeletedBy(expense.getDeletedBy());
        response.setDeletedAt(expense.getDeletedAt());
        response.setCreatedAt(expense.getCreatedAt());
        response.setUpdatedAt(expense.getUpdatedAt());

        List<SplitResponse> splitResponses = new ArrayList<>();
        for (ExpenseSplit split : splits) {
            splitResponses.add(new SplitResponse(split.getUserId(), split.getAmount()));
        }
        response.setSplits(splitResponses);
        return response;
    }
}
