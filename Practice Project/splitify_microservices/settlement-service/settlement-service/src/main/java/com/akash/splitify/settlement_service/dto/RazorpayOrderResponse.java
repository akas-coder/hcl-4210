package com.akash.splitify.settlement_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RazorpayOrderResponse {
    private String orderId;
    private long amountInPaise;
    private String currency;
    private String keyId;
    private String groupName;
}
