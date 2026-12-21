package com.akash.splitify.settlement_service.service;

import com.akash.splitify.settlement_service.client.GroupClient;
import com.akash.splitify.settlement_service.client.NotificationClient;
import com.akash.splitify.settlement_service.client.UserClient;
import com.akash.splitify.settlement_service.dto.GroupDto;
import com.akash.splitify.settlement_service.dto.RazorpayOrderRequest;
import com.akash.splitify.settlement_service.dto.RazorpayOrderResponse;
import com.akash.splitify.settlement_service.dto.RazorpayVerifyRequest;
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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    @Value("${razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Transactional
    public SettlementResponse createSettlement(SettlementRequest request, Long authenticatedUserId) {
        validateSettlementParticipants(request.getGroupId(), request.getPaidBy(), request.getPaidTo(), authenticatedUserId);

        Settlement settlement = new Settlement();
        settlement.setGroupId(request.getGroupId());
        settlement.setPaidBy(request.getPaidBy());
        settlement.setPaidTo(request.getPaidTo());
        settlement.setAmount(request.getAmount().setScale(2, RoundingMode.DOWN));
        settlement.setPaymentMethod("MANUAL");
        settlement.setCreatedAt(LocalDateTime.now());

        Settlement saved = settlementRepository.save(settlement);
        Long actorId = authenticatedUserId != null ? authenticatedUserId : request.getPaidBy();
        notifySettlement(saved, actorId);

        return toResponse(saved);
    }

    public RazorpayOrderResponse createRazorpayOrder(RazorpayOrderRequest request, Long authenticatedUserId) {
        validateSettlementParticipants(request.getGroupId(), request.getPaidBy(), request.getPaidTo(), authenticatedUserId);
        ensureRazorpayConfigured();

        long amountInPaise = request.getAmount()
                .setScale(2, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();
        if (amountInPaise < 100) {
            throw new RuntimeException("Minimum Razorpay settlement amount is ₹1.00");
        }

        String receipt = "splitify_g" + request.getGroupId() + "_" + System.currentTimeMillis();
        String payload = "{\"amount\":" + amountInPaise + ",\"currency\":\"INR\",\"receipt\":\"" + receipt + "\"}";
        String credentials = Base64.getEncoder()
                .encodeToString((razorpayKeyId.trim() + ":" + razorpayKeySecret.trim()).getBytes(StandardCharsets.UTF_8));

        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.razorpay.com/v1/orders"))
                    .header("Authorization", "Basic " + credentials)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> httpRes = client.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (httpRes.statusCode() < 200 || httpRes.statusCode() >= 300) {
                log.error("Razorpay order creation failed ({}): {}", httpRes.statusCode(), httpRes.body());
                throw new RuntimeException("Failed to create Razorpay order (status " + httpRes.statusCode() + ")");
            }

            Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(httpRes.body());
            if (!matcher.find()) {
                throw new RuntimeException("Invalid response from Razorpay order API");
            }
            String orderId = matcher.group(1);

            GroupDto group = safeGetGroup(request.getGroupId());
            RazorpayOrderResponse response = new RazorpayOrderResponse();
            response.setOrderId(orderId);
            response.setAmountInPaise(amountInPaise);
            response.setCurrency("INR");
            response.setKeyId(razorpayKeyId.trim());
            response.setGroupName(group != null && group.getName() != null ? group.getName() : "Group #" + request.getGroupId());
            return response;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RuntimeException("Error communicating with Razorpay: " + ex.getMessage());
        }
    }

    @Transactional
    public SettlementResponse verifyAndRecordRazorpaySettlement(RazorpayVerifyRequest request, Long authenticatedUserId) {
        validateSettlementParticipants(request.getGroupId(), request.getPaidBy(), request.getPaidTo(), authenticatedUserId);
        ensureRazorpayConfigured();

        String data = request.getRazorpayOrderId().trim() + "|" + request.getRazorpayPaymentId().trim();
        String expectedSignature = hmacSha256Hex(data, razorpayKeySecret.trim());
        boolean valid = MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                request.getRazorpaySignature().trim().getBytes(StandardCharsets.UTF_8)
        );
        if (!valid) {
            throw new RuntimeException("Invalid Razorpay payment signature");
        }

        Settlement settlement = new Settlement();
        settlement.setGroupId(request.getGroupId());
        settlement.setPaidBy(request.getPaidBy());
        settlement.setPaidTo(request.getPaidTo());
        settlement.setAmount(request.getAmount().setScale(2, RoundingMode.DOWN));
        settlement.setPaymentMethod("RAZORPAY");
        settlement.setRazorpayOrderId(request.getRazorpayOrderId().trim());
        settlement.setRazorpayPaymentId(request.getRazorpayPaymentId().trim());
        settlement.setCreatedAt(LocalDateTime.now());

        Settlement saved = settlementRepository.save(settlement);
        Long actorId = authenticatedUserId != null ? authenticatedUserId : request.getPaidBy();
        notifySettlement(saved, actorId);

        return toResponse(saved);
    }

    private void validateSettlementParticipants(Long groupId, Long paidBy, Long paidTo, Long authenticatedUserId) {
        if (authenticatedUserId != null && !isMember(groupId, authenticatedUserId)) {
            throw new RuntimeException("You are not a member of group " + groupId);
        }
        if (paidBy.equals(paidTo)) {
            throw new RuntimeException("paidBy and paidTo cannot be the same user");
        }
        if (!isMember(groupId, paidBy)) {
            throw new RuntimeException("User " + paidBy + " is not a member of group " + groupId);
        }
        if (!isMember(groupId, paidTo)) {
            throw new RuntimeException("User " + paidTo + " is not a member of group " + groupId);
        }
    }

    private void ensureRazorpayConfigured() {
        if (razorpayKeyId == null || razorpayKeyId.isBlank()
                || razorpayKeySecret == null || razorpayKeySecret.isBlank()) {
            throw new RuntimeException("Razorpay test keys are not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in settlement-service.");
        }
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to verify Razorpay signature: " + ex.getMessage());
        }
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
        response.setPaymentMethod(settlement.getPaymentMethod());
        response.setRazorpayOrderId(settlement.getRazorpayOrderId());
        response.setRazorpayPaymentId(settlement.getRazorpayPaymentId());
        response.setCreatedAt(settlement.getCreatedAt());
        return response;
    }
}
