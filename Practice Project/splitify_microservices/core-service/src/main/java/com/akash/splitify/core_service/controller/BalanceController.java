package com.akash.splitify.core_service.controller;

import com.akash.splitify.core_service.dto.DebtResponse;
import com.akash.splitify.core_service.dto.UserBalance;
import com.akash.splitify.core_service.repository.GroupMemberRepository;
import com.akash.splitify.core_service.service.BalanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/balances")
public class BalanceController {

    @Autowired
    private BalanceService balanceService;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    private void ensureGroupMember(Long groupId, Long currentUserId) {
        if (currentUserId != null && !groupMemberRepository.existsByGroupIdAndUserId(groupId, currentUserId)) {
            throw new SecurityException("You are not a member of group " + groupId);
        }
    }

    @GetMapping("/group/{groupId}")
    public List<UserBalance> getGroupBalances(
            @PathVariable Long groupId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        ensureGroupMember(groupId, currentUserId);
        return balanceService.getGroupBalances(groupId);
    }

    @GetMapping("/group/{groupId}/simplified")
    public List<DebtResponse> getSimplifiedDebts(
            @PathVariable Long groupId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        ensureGroupMember(groupId, currentUserId);
        return balanceService.getSimplifiedDebts(groupId);
    }

    @GetMapping("/group/{groupId}/user/{userId}")
    public UserBalance getUserBalance(
            @PathVariable Long groupId,
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        ensureGroupMember(groupId, currentUserId);
        return balanceService.getUserBalance(groupId, userId);
    }
}