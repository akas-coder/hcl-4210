package com.akash.splitify.group_service.dto;

import jakarta.validation.constraints.NotNull;

public class MemberRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}