package com.auth.reglog.service.payment;

import com.auth.reglog.config.PaymentProperties;
import com.auth.reglog.dto.request.VerifyPaymentRequest;
import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.PaymentProvider;
import com.auth.reglog.entity.PaymentStatus;
import com.auth.reglog.exception.PaymentException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cashfree Original Payment Gateway (PG API v2023-08-01).
 * Uses configurable baseUrl (default https://api.cashfree.com/pg for production/original gateway).
 */
@Service
public class CashfreeGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(CashfreeGateway.class);

    private final PaymentProperties properties;
    private final RestTemplate restTemplate;
    private final GatewayRetryHelper retryHelper;
    private final ObjectMapper objectMapper;

    public CashfreeGateway(PaymentProperties properties,
                           @Qualifier("paymentRestTemplate") RestTemplate restTemplate,
                           GatewayRetryHelper retryHelper,
                           ObjectMapper objectMapper) {
        this.properties = properties;
        this.restTemplate = restTemplate;
        this.retryHelper = retryHelper;
        this.objectMapper = objectMapper;
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.CASHFREE;
    }

    @Override
    public boolean isEnabled() {
        return properties.getCashfree().isEnabled();
    }

    @Override
    public boolean isConfigured() {
        return properties.getCashfree().isConfigured();
    }

    @Override
    public PaymentProviderInfoResponse getProviderInfo() {
        String mode = properties.getCashfree().getMode();
        String badge = "production".equalsIgnoreCase(mode) ? "Live Gateway" : "Sandbox";
        return new PaymentProviderInfoResponse(
            PaymentProvider.CASHFREE,
            "Cashfree Payments",
            true,
            isEnabled(),
            isConfigured(),
            "Instant UPI, RuPay, Credit/Debit Cards & NetBanking",
            badge
        );
    }

    @Override
    public GatewayModels.GatewayOrderResult createOrder(Order order, Payment payment, String returnUrl) {
        ensureConfigured();

        // Cashfree requires unique order_id per payment attempt with [A-Za-z0-9_-]
        String cfOrderId = order.getOrderNumber() + "_A" + payment.getAttemptNumber();

        Map<String, Object> customerDetails = new LinkedHashMap<>();
        customerDetails.put("customer_id", "USER_" + order.getUser().getId());
        customerDetails.put("customer_name", order.getShippingName());
        customerDetails.put("customer_email", order.getUser().getEmail());
        customerDetails.put("customer_phone", sanitizePhone(order.getShippingPhone()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("order_id", cfOrderId);
        body.put("order_amount", order.getTotalAmount());
        body.put("order_currency", order.getCurrency());
        body.put("customer_details", customerDetails);

        if (returnUrl != null && !returnUrl.isBlank()) {
            body.put("order_meta", Map.of("return_url", returnUrl));
        }

        HttpHeaders headers = buildHeaders();
        headers.set("x-idempotency-key", payment.getIdempotencyKey());
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        String url = properties.getCashfree().getBaseUrl() + "/orders";

        JsonNode response = retryHelper.executeWithRetry("Cashfree", "createOrder", () ->
            restTemplate.exchange(url, HttpMethod.POST, entity, JsonNode.class).getBody()
        );

        if (response == null || !response.hasNonNull("payment_session_id")) {
            throw new PaymentException(
                HttpStatus.BAD_GATEWAY,
                "GATEWAY_INVALID_RESPONSE",
                "Cashfree did not return a payment session. Please retry.",
                true,
                "RETRY_PAYMENT"
            );
        }

        String sessionId = response.get("payment_session_id").asText();
        String returnedOrderId = response.path("order_id").asText(cfOrderId);

        return new GatewayModels.GatewayOrderResult(
            returnedOrderId,
            sessionId,
            null,
            properties.getCashfree().getMode(),
            false,
            "Cashfree payment session initialized"
        );
    }

    @Override
    public GatewayModels.GatewayVerificationResult verifyPayment(Order order, Payment payment, VerifyPaymentRequest request) {
        ensureConfigured();

        String cfOrderId = request.getProviderOrderId() != null ? request.getProviderOrderId() : payment.getProviderOrderId();
        GatewayModels.GatewayStatusResult statusResult = fetchPaymentStatusForOrderId(cfOrderId);

        if (statusResult.status() != PaymentStatus.SUCCESS) {
            return new GatewayModels.GatewayVerificationResult(
                false,
                statusResult.providerPaymentId(),
                statusResult.paidAmount(),
                order.getCurrency(),
                statusResult.failureReason() != null ? statusResult.failureReason() : "Cashfree payment has not succeeded yet"
            );
        }

        if (statusResult.paidAmount().compareTo(order.getTotalAmount()) != 0) {
            return new GatewayModels.GatewayVerificationResult(
                false,
                statusResult.providerPaymentId(),
                statusResult.paidAmount(),
                order.getCurrency(),
                "Paid amount mismatch: expected " + order.getTotalAmount() + ", received " + statusResult.paidAmount()
            );
        }

        return new GatewayModels.GatewayVerificationResult(
            true,
            statusResult.providerPaymentId(),
            statusResult.paidAmount(),
            order.getCurrency(),
            null
        );
    }

    @Override
    public GatewayModels.GatewayStatusResult fetchPaymentStatus(Order order, Payment payment) {
        if (!isConfigured() || payment.getProviderOrderId() == null) {
            return new GatewayModels.GatewayStatusResult(PaymentStatus.PENDING, null, BigDecimal.ZERO, null);
        }
        return fetchPaymentStatusForOrderId(payment.getProviderOrderId());
    }

    private GatewayModels.GatewayStatusResult fetchPaymentStatusForOrderId(String cfOrderId) {
        String url = properties.getCashfree().getBaseUrl() + "/orders/" + cfOrderId + "/payments";
        HttpEntity<Void> entity = new HttpEntity<>(buildHeaders());

        JsonNode paymentsArray = retryHelper.executeWithRetry("Cashfree", "fetchPayments", () ->
            restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class).getBody()
        );

        if (paymentsArray != null && paymentsArray.isArray()) {
            for (JsonNode p : paymentsArray) {
                String st = p.path("payment_status").asText("");
                String cfPayId = p.path("cf_payment_id").asText(null);
                BigDecimal amt = p.has("payment_amount") ? new BigDecimal(p.get("payment_amount").asText("0")) : BigDecimal.ZERO;

                if ("SUCCESS".equalsIgnoreCase(st)) {
                    return new GatewayModels.GatewayStatusResult(PaymentStatus.SUCCESS, cfPayId, amt, null);
                }
                if ("FAILED".equalsIgnoreCase(st) || "USER_DROPPED".equalsIgnoreCase(st)) {
                    String msg = p.path("payment_message").asText("Payment declined or cancelled");
                    return new GatewayModels.GatewayStatusResult(PaymentStatus.FAILED, cfPayId, amt, msg);
                }
            }
        }
        return new GatewayModels.GatewayStatusResult(PaymentStatus.PENDING, null, BigDecimal.ZERO, null);
    }

    @Override
    public GatewayModels.GatewayWebhookEvent parseAndVerifyWebhook(String rawBody, Map<String, String> headers) {
        String secret = properties.getCashfree().getSecretKey();
        String sigHeader = getHeaderIgnoreCase(headers, "x-webhook-signature");
        String tsHeader = getHeaderIgnoreCase(headers, "x-webhook-timestamp");

        if (secret == null || secret.isBlank() || sigHeader == null || tsHeader == null) {
            return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "Missing Cashfree signature headers");
        }

        String computed = HmacUtil.hmacSha256Base64(tsHeader + rawBody, secret);
        if (!HmacUtil.secureEquals(computed, sigHeader)) {
            log.warn("Cashfree webhook signature mismatch");
            return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "Invalid Cashfree webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String type = root.path("type").asText("");
            JsonNode data = root.path("data");
            String cfOrderId = data.path("order").path("order_id").asText(null);
            String cfPaymentId = data.path("payment").path("cf_payment_id").asText(null);
            BigDecimal amount = data.path("payment").has("payment_amount")
                ? new BigDecimal(data.path("payment").get("payment_amount").asText("0"))
                : BigDecimal.ZERO;
            String message = data.path("payment").path("payment_message").asText(null);

            PaymentStatus resolved = switch (type) {
                case "PAYMENT_SUCCESS_WEBHOOK" -> PaymentStatus.SUCCESS;
                case "PAYMENT_FAILED_WEBHOOK", "PAYMENT_USER_DROPPED_WEBHOOK" -> PaymentStatus.FAILED;
                default -> PaymentStatus.PENDING;
            };

            return new GatewayModels.GatewayWebhookEvent(true, type, cfOrderId, cfPaymentId, resolved, amount, message);
        } catch (Exception ex) {
            return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "Malformed Cashfree webhook payload");
        }
    }

    @Override
    public GatewayModels.GatewayRefundResult initiateRefund(Payment payment, BigDecimal amount, String reason) {
        if (!isConfigured() || payment.getProviderOrderId() == null) {
            return new GatewayModels.GatewayRefundResult(false, null, "Cashfree not configured or order ID missing");
        }

        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("refund_amount", amount);
            body.put("refund_id", "REF_" + payment.getOrder().getOrderNumber() + "_" + payment.getAttemptNumber());
            body.put("refund_note", reason != null ? reason : "Out of stock auto-refund");

            String url = properties.getCashfree().getBaseUrl() + "/orders/" + payment.getProviderOrderId() + "/refunds";
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, buildHeaders());
            JsonNode res = retryHelper.executeWithRetry("Cashfree", "initiateRefund", () ->
                restTemplate.exchange(url, HttpMethod.POST, entity, JsonNode.class).getBody()
            );
            String refundId = res != null ? res.path("cf_refund_id").asText(null) : null;
            return new GatewayModels.GatewayRefundResult(refundId != null, refundId, refundId == null ? "No refund ID returned" : null);
        } catch (Exception ex) {
            return new GatewayModels.GatewayRefundResult(false, null, ex.getMessage());
        }
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new PaymentException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "GATEWAY_NOT_CONFIGURED",
                "Cashfree credentials are not configured yet. Please add CASHFREE_APP_ID and CASHFREE_SECRET_KEY in .env or choose Cash on Delivery.",
                true,
                "SWITCH_PROVIDER"
            );
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-client-id", properties.getCashfree().getAppId());
        headers.set("x-client-secret", properties.getCashfree().getSecretKey());
        headers.set("x-api-version", properties.getCashfree().getApiVersion());
        return headers;
    }

    private String sanitizePhone(String phone) {
        if (phone == null) return "9999999999";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() > 10) {
            digits = digits.substring(digits.length() - 10);
        }
        return digits.length() == 10 ? digits : "9999999999";
    }

    private String getHeaderIgnoreCase(Map<String, String> headers, String key) {
        if (headers == null) return null;
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
