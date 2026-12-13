package com.akash.splitify.settlement_service.controller;

import com.akash.splitify.settlement_service.dto.SettlementRequest;
import com.akash.splitify.settlement_service.dto.SettlementResponse;
import com.akash.splitify.settlement_service.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/settlements")
public class SettlementController {

    @Autowired
    private SettlementService settlementService;

    @PostMapping
    public SettlementResponse createSettlement(@Valid @RequestBody SettlementRequest request) {
        return settlementService.createSettlement(request);
    }

    @GetMapping("/{id}")
    public SettlementResponse getSettlementById(@PathVariable Long id) {
        return settlementService.getSettlementById(id);
    }

    // used by balance-service
    @GetMapping("/group/{groupId}")
    public List<SettlementResponse> getSettlementsByGroup(@PathVariable Long groupId) {
        return settlementService.getSettlementsByGroup(groupId);
    }
}