package com.auth.reglog.service.payment;

import com.auth.reglog.config.PaymentProperties;
import com.auth.reglog.dto.request.VerifyPaymentRequest;
import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.PaymentProvider;
import com.auth.reglog.entity.PaymentStatus;
import com.auth.reglog.exception.PaymentException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Cash on Delivery (COD) Payment Gateway implementation.
 */
@Service
public class CodGateway implements PaymentGateway {

    private final PaymentProperties properties;

    public CodGateway(PaymentProperties properties) {
        this.properties = properties;
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.COD;
    }

    @Override
    public boolean isEnabled() {
        return properties.getCod().isEnabled();
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public PaymentProviderInfoResponse getProviderInfo() {
        return new PaymentProviderInfoResponse(
            PaymentProvider.COD,
            "Cash on Delivery",
            false,
            isEnabled(),
            true,
            "Pay via cash or UPI upon white-glove doorstep delivery",
            "Pay at Doorstep"
        );
    }

    @Override
    public GatewayModels.GatewayOrderResult createOrder(Order order, Payment payment, String returnUrl) {
        BigDecimal maxCod = properties.getCod().getMaxAmount();
        if (maxCod != null && order.getTotalAmount().compareTo(maxCod) > 0) {
            throw new PaymentException(
                HttpStatus.BAD_REQUEST,
                "COD_LIMIT_EXCEEDED",
                "Cash on Delivery is only available for orders up to ₹" + maxCod.toPlainString() + ". Please pay online.",
                true,
                "SWITCH_PROVIDER"
            );
        }

        return new GatewayModels.GatewayOrderResult(
            "COD-" + order.getOrderNumber(),
            null,
            null,
            "cod",
            true,
            "Cash on Delivery order confirmed"
        );
    }

    @Override
    public GatewayModels.GatewayVerificationResult verifyPayment(Order order, Payment payment, VerifyPaymentRequest request) {
        return new GatewayModels.GatewayVerificationResult(
            true,
            "COD-" + order.getOrderNumber(),
            order.getTotalAmount(),
            order.getCurrency(),
            null
        );
    }

    @Override
    public GatewayModels.GatewayStatusResult fetchPaymentStatus(Order order, Payment payment) {
        return new GatewayModels.GatewayStatusResult(
            PaymentStatus.PENDING,
            payment.getProviderOrderId(),
            order.getTotalAmount(),
            null
        );
    }

    @Override
    public GatewayModels.GatewayWebhookEvent parseAndVerifyWebhook(String rawBody, Map<String, String> headers) {
        return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "COD does not accept webhooks");
    }

    @Override
    public GatewayModels.GatewayRefundResult initiateRefund(Payment payment, BigDecimal amount, String reason) {
        return new GatewayModels.GatewayRefundResult(true, "COD-CANCELLED", null);
    }
}
