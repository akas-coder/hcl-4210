package com.akash.splitify.balance_service.client;

import com.akash.splitify.balance_service.dto.SettlementResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "settlement-service")
public interface SettlementClient {

    @GetMapping("/api/settlements/group/{groupId}")
    List<SettlementResponse> getSettlementsByGroup(@PathVariable("groupId") Long groupId);
}