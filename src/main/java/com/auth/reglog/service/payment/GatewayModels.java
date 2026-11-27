package com.auth.reglog.service.payment;

import com.auth.reglog.entity.PaymentStatus;

import java.math.BigDecimal;

public final class GatewayModels {

    private GatewayModels() {}

    public record GatewayOrderResult(
        String providerOrderId,
        String paymentSessionId,
        String publicKey,
        String mode,
        boolean instantConfirmed,
        String message
    ) {}

    public record GatewayVerificationResult(
        boolean verified,
        String providerPaymentId,
        BigDecimal paidAmount,
        String currency,
        String failureReason
    ) {}

    public record GatewayStatusResult(
        PaymentStatus status,
        String providerPaymentId,
        BigDecimal paidAmount,
        String failureReason
    ) {}

    public record GatewayWebhookEvent(
        boolean signatureValid,
        String eventType,
        String providerOrderId,
        String providerPaymentId,
        PaymentStatus resolvedStatus,
        BigDecimal amount,
        String failureReason
    ) {}

    public record GatewayRefundResult(
        boolean initiated,
        String refundId,
        String failureReason
    ) {}
}
