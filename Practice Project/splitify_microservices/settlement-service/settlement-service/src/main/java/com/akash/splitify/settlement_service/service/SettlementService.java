package com.akash.splitify.settlement_service.service;

import com.akash.splitify.settlement_service.client.GroupClient;
import com.akash.splitify.settlement_service.dto.SettlementRequest;
import com.akash.splitify.settlement_service.dto.SettlementResponse;
import com.akash.splitify.settlement_service.entity.Settlement;
import com.akash.splitify.settlement_service.exception.ResourceNotFoundException;
import com.akash.splitify.settlement_service.repository.SettlementRepository;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SettlementService {

    @Autowired
    private SettlementRepository settlementRepository;

    @Autowired
    private GroupClient groupClient;

    public SettlementResponse createSettlement(SettlementRequest request) {
        // nobody can pay themselves
        if (request.getPaidBy().equals(request.getPaidTo())) {
            throw new RuntimeException("paidBy and paidTo cannot be the same user");
        }

        // both users must be members of the group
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
        return toResponse(saved);
    }

    public SettlementResponse getSettlementById(Long id) {
        Settlement settlement = settlementRepository.findById(id).orElse(null);
        if (settlement == null) {
            throw new ResourceNotFoundException("Settlement not found with id " + id);
        }
        return toResponse(settlement);
    }

    // used by balance-service
    public List<SettlementResponse> getSettlementsByGroup(Long groupId) {
        List<Settlement> settlements = settlementRepository.findByGroupId(groupId);
        List<SettlementResponse> result = new ArrayList<>();

        for (Settlement settlement : settlements) {
            result.add(toResponse(settlement));
        }
        return result;
    }

    // asks group-service; a 404 from it means the group does not exist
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