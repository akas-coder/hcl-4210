package com.akash.splitify.group_service.client;

import com.akash.splitify.group_service.dto.UserBalanceDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "balance-service")
public interface BalanceClient {

    @GetMapping("/api/balances/group/{groupId}/user/{userId}")
    UserBalanceDto getUserBalance(@PathVariable("groupId") Long groupId, @PathVariable("userId") Long userId);
}
