package com.auth.reglog.dto.response;

import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.PaymentProvider;

import java.math.BigDecimal;

public class PaymentInitiationResponse {

    private String orderNumber;
    private OrderStatus orderStatus;
    private PaymentProvider provider;
    private BigDecimal amount;
    private String currency;
    private int attemptNumber;
    private int maxRetries;
    private String providerOrderId;
    private String paymentSessionId; // Used by Cashfree SDK
    private String publicKey;        // Used by Razorpay Checkout JS
    private String mode;             // e.g. test, production, cod
    private boolean instantConfirmed;
    private String message;

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public OrderStatus getOrderStatus() { return orderStatus; }
    public void setOrderStatus(OrderStatus orderStatus) { this.orderStatus = orderStatus; }
    public PaymentProvider getProvider() { return provider; }
    public void setProvider(PaymentProvider provider) { this.provider = provider; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getAttemptNumber() { return attemptNumber; }
    public void setAttemptNumber(int attemptNumber) { this.attemptNumber = attemptNumber; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String providerOrderId) { this.providerOrderId = providerOrderId; }
    public String getPaymentSessionId() { return paymentSessionId; }
    public void setPaymentSessionId(String paymentSessionId) { this.paymentSessionId = paymentSessionId; }
    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public boolean isInstantConfirmed() { return instantConfirmed; }
    public void setInstantConfirmed(boolean instantConfirmed) { this.instantConfirmed = instantConfirmed; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
