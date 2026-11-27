package com.auth.reglog.service.payment;

import com.auth.reglog.dto.request.VerifyPaymentRequest;
import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.PaymentProvider;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Pluggable Payment Gateway Strategy interface.
 * Implement this interface as a @Service to add any new provider in the future.
 */
public interface PaymentGateway {

    PaymentProvider getProvider();

    boolean isEnabled();

    boolean isConfigured();

    PaymentProviderInfoResponse getProviderInfo();

    GatewayModels.GatewayOrderResult createOrder(Order order, Payment payment, String returnUrl);

    GatewayModels.GatewayVerificationResult verifyPayment(Order order, Payment payment, VerifyPaymentRequest request);

    GatewayModels.GatewayStatusResult fetchPaymentStatus(Order order, Payment payment);

    GatewayModels.GatewayWebhookEvent parseAndVerifyWebhook(String rawBody, Map<String, String> headers);

    GatewayModels.GatewayRefundResult initiateRefund(Payment payment, BigDecimal amount, String reason);
}
