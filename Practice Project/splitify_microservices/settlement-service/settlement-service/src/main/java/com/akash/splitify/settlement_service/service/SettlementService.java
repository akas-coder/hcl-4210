package com.akash.splitify.settlement_service.service;

import com.akash.splitify.settlement_service.client.GroupClient;
import com.akash.splitify.settlement_service.client.NotificationClient;
import com.akash.splitify.settlement_service.client.UserClient;
import com.akash.splitify.settlement_service.dto.GroupDto;
import com.akash.splitify.settlement_service.dto.ReminderRequest;
import com.akash.splitify.settlement_service.dto.SendNotificationRequest;
import com.akash.splitify.settlement_service.dto.SettlementRequest;
import com.akash.splitify.settlement_service.dto.SettlementResponse;
import com.akash.splitify.settlement_service.dto.UserDto;
import com.akash.splitify.settlement_service.entity.Settlement;
import com.akash.splitify.settlement_service.exception.ResourceNotFoundException;
import com.akash.splitify.settlement_service.repository.SettlementRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SettlementService {

    private static final Logger log = LoggerFactory.getLogger(SettlementService.class);

    @Autowired
    private SettlementRepository settlementRepository;

    @Autowired
    private GroupClient groupClient;

    @Autowired
    private UserClient userClient;

    @Autowired
    private NotificationClient notificationClient;

    @Value("${splitify.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Transactional
    public SettlementResponse createSettlement(SettlementRequest request, Long authenticatedUserId) {
        if (authenticatedUserId != null && !isMember(request.getGroupId(), authenticatedUserId)) {
            throw new RuntimeException("You are not a member of group " + request.getGroupId());
        }
        if (request.getPaidBy().equals(request.getPaidTo())) {
            throw new RuntimeException("paidBy and paidTo cannot be the same user");
        }
        if (!isMember(request.getGroupId(), request.getPaidBy())) {
            throw new RuntimeException("User " + request.getPaidBy() + " is not a member of group " + request.getGroupId());
        }
        if (!isMember(request.getGroupId(), request.getPaidTo())) {
            throw new RuntimeException("User " + request.getPaidTo() + " is not a member of group " + request.getGroupId());
        }

        Settlement settlement = new Settlement();
        settlement.setGroupId(request.getGroupId());
        settlement.setPaidBy(request.getPaidBy());
        settlement.setPaidTo(request.getPaidTo());
        settlement.setAmount(request.getAmount().setScale(2, RoundingMode.DOWN));
        settlement.setCreatedAt(LocalDateTime.now());

        Settlement saved = settlementRepository.save(settlement);
        Long actorId = authenticatedUserId != null ? authenticatedUserId : request.getPaidBy();
        notifySettlement(saved, actorId);

        return toResponse(saved);
    }

    public SettlementResponse getSettlementById(Long id, Long authenticatedUserId) {
        Settlement settlement = settlementRepository.findById(id).orElse(null);
        if (settlement == null) {
            throw new ResourceNotFoundException("Settlement not found with id " + id);
        }
        if (authenticatedUserId != null && !isMember(settlement.getGroupId(), authenticatedUserId)) {
            throw new RuntimeException("You are not authorized to view this settlement");
        }
        return toResponse(settlement);
    }

    public List<SettlementResponse> getSettlementsByGroup(Long groupId, Long authenticatedUserId) {
        if (authenticatedUserId != null && !isMember(groupId, authenticatedUserId)) {
            throw new RuntimeException("You are not authorized to view settlements for group " + groupId);
        }
        List<Settlement> settlements = settlementRepository.findByGroupId(groupId);
        List<SettlementResponse> result = new ArrayList<>();

        for (Settlement settlement : settlements) {
            result.add(toResponse(settlement));
        }
        return result;
    }

    public void sendPaymentReminder(ReminderRequest request, Long authenticatedUserId) {
        if (authenticatedUserId != null && !isMember(request.getGroupId(), authenticatedUserId)) {
            throw new RuntimeException("You are not a member of group " + request.getGroupId());
        }
        if (!isMember(request.getGroupId(), request.getToUserId())) {
            throw new RuntimeException("User " + request.getToUserId() + " is not a member of group " + request.getGroupId());
        }

        GroupDto group = safeGetGroup(request.getGroupId());
        String groupName = group != null ? group.getName() : "Group #" + request.getGroupId();
        UserDto sender = safeGetUser(authenticatedUserId);
        UserDto recipient = safeGetUser(request.getToUserId());
        if (recipient == null) {
            throw new ResourceNotFoundException("Recipient user not found");
        }

        String senderName = sender != null ? sender.getName() : "A group member";
        String link = frontendUrl + "/groups/" + request.getGroupId();

        SendNotificationRequest req = new SendNotificationRequest();
        req.setUserId(recipient.getId());
        req.setRecipientEmail(recipient.getEmail());
        req.setType("PAYMENT_REMINDER");
        req.setTitle("Payment reminder in " + groupName);
        req.setMessage(senderName + " sent a reminder to settle ₹"
                + request.getAmount().setScale(2, RoundingMode.DOWN) + " in \"" + groupName + "\".");
        req.setEmailSubject("Payment Reminder – " + groupName);
        req.setEmailBody(
                "Hello " + recipient.getName() + ",\n\n" +
                senderName + " sent you a friendly reminder to settle ₹"
                + request.getAmount().setScale(2, RoundingMode.DOWN)
                + " in group \"" + groupName + "\".\n\n" +
                "Open Splitify to settle up: " + link
        );
        req.setGroupId(request.getGroupId());
        req.setSendEmail(true);
        notificationClient.send(req);
    }

    private void notifySettlement(Settlement settlement, Long actorId) {
        try {
            GroupDto group = safeGetGroup(settlement.getGroupId());
            String groupName = group != null ? group.getName() : "Group #" + settlement.getGroupId();
            UserDto payer = safeGetUser(settlement.getPaidBy());
            UserDto receiver = safeGetUser(settlement.getPaidTo());
            String payerName = payer != null ? payer.getName() : "User #" + settlement.getPaidBy();
            String receiverName = receiver != null ? receiver.getName() : "User #" + settlement.getPaidTo();
            String link = frontendUrl + "/groups/" + settlement.getGroupId();

            for (UserDto target : new UserDto[]{payer, receiver}) {
                if (target == null || target.getId().equals(actorId)) {
                    continue;
                }
                SendNotificationRequest req = new SendNotificationRequest();
                req.setUserId(target.getId());
                req.setRecipientEmail(target.getEmail());
                req.setType("SETTLEMENT_RECORDED");
                req.setTitle("Settlement recorded in " + groupName);
                req.setMessage(payerName + " paid " + receiverName + " ₹" + settlement.getAmount() + " in \"" + groupName + "\".");
                req.setEmailSubject("Settlement Recorded – " + groupName);
                req.setEmailBody(
                        "Hello " + target.getName() + ",\n\n" +
                        "A payment of ₹" + settlement.getAmount() + " from " + payerName + " to " + receiverName
                        + " was recorded in \"" + groupName + "\".\n\n" +
                        "View your updated balance: " + link
                );
                req.setGroupId(settlement.getGroupId());
                req.setSendEmail(true);
                req.setDedupeKey("SETTLE-" + settlement.getId() + "-" + target.getId());
                notificationClient.send(req);
            }
        } catch (Exception ex) {
            log.warn("Failed to send settlement notification for {}: {}", settlement.getId(), ex.getMessage());
        }
    }

    private GroupDto safeGetGroup(Long groupId) {
        try {
            return groupClient.getGroupById(groupId);
        } catch (Exception e) {
            return null;
        }
    }

    private UserDto safeGetUser(Long userId) {
        if (userId == null) return null;
        try {
            return userClient.getUserById(userId);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isMember(Long groupId, Long userId) {
        try {
            return groupClient.isMember(groupId, userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Group not found with id " + groupId);
        }
    }

    private SettlementResponse toResponse(Settlement settlement) {
        SettlementResponse response = new SettlementResponse();
        response.setId(settlement.getId());
        response.setGroupId(settlement.getGroupId());
        response.setPaidBy(settlement.getPaidBy());
        response.setPaidTo(settlement.getPaidTo());
        response.setAmount(settlement.getAmount());
        response.setCreatedAt(settlement.getCreatedAt());
        return response;
    }
}
