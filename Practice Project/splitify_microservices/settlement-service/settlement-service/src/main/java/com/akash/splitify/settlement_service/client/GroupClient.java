package com.akash.splitify.settlement_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "group-service")
public interface GroupClient {

    @GetMapping("/api/groups/{groupId}/members/{userId}")
    Boolean isMember(@PathVariable("groupId") Long groupId, @PathVariable("userId") Long userId);
}