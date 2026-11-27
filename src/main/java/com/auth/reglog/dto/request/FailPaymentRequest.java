package com.auth.reglog.dto.request;

import jakarta.validation.constraints.NotBlank;

public class FailPaymentRequest {

    @NotBlank(message = "Order number is required")
    private String orderNumber;

    private String providerOrderId;

    private String reason;

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String providerOrderId) { this.providerOrderId = providerOrderId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
