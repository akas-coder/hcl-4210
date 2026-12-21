package com.akash.splitify.settlement_service.controller;

import com.akash.splitify.settlement_service.dto.RazorpayOrderRequest;
import com.akash.splitify.settlement_service.dto.RazorpayOrderResponse;
import com.akash.splitify.settlement_service.dto.RazorpayVerifyRequest;
import com.akash.splitify.settlement_service.dto.ReminderRequest;
import com.akash.splitify.settlement_service.dto.SettlementRequest;
import com.akash.splitify.settlement_service.dto.SettlementResponse;
import com.akash.splitify.settlement_service.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/settlements")
public class SettlementController {

    @Autowired
    private SettlementService settlementService;

    @PostMapping
    public SettlementResponse createSettlement(
            @Valid @RequestBody SettlementRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return settlementService.createSettlement(request, currentUserId);
    }

    @GetMapping("/{id}")
    public SettlementResponse getSettlementById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return settlementService.getSettlementById(id, currentUserId);
    }

    // used by balance-service and frontend
    @GetMapping("/group/{groupId}")
    public List<SettlementResponse> getSettlementsByGroup(
            @PathVariable Long groupId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return settlementService.getSettlementsByGroup(groupId, currentUserId);
    }

    @PostMapping("/remind")
    public Map<String, String> sendReminder(
            @Valid @RequestBody ReminderRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        settlementService.sendPaymentReminder(request, currentUserId);
        return Map.of("status", "Reminder sent");
    }

    @PostMapping("/razorpay/order")
    public RazorpayOrderResponse createRazorpayOrder(
            @Valid @RequestBody RazorpayOrderRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return settlementService.createRazorpayOrder(request, currentUserId);
    }

    @PostMapping("/razorpay/verify")
    public SettlementResponse verifyRazorpayPayment(
            @Valid @RequestBody RazorpayVerifyRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        return settlementService.verifyAndRecordRazorpaySettlement(request, currentUserId);
    }
}
