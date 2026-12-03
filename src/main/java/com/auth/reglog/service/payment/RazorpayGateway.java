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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Razorpay (Test/Live) Payment Gateway implementation.
 */
@Service
public class RazorpayGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(RazorpayGateway.class);

    private final PaymentProperties properties;
    private final RestTemplate restTemplate;
    private final GatewayRetryHelper retryHelper;
    private final ObjectMapper objectMapper;

    public RazorpayGateway(PaymentProperties properties,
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
        return PaymentProvider.RAZORPAY;
    }

    @Override
    public boolean isEnabled() {
        return properties.getRazorpay().isEnabled();
    }

    @Override
    public boolean isConfigured() {
        return properties.getRazorpay().isConfigured();
    }

    @Override
    public PaymentProviderInfoResponse getProviderInfo() {
        String keyId = properties.getRazorpay().getKeyId();
        boolean simulated = isTestSimulationMode();
        boolean isTest = simulated || (keyId != null && keyId.startsWith("rzp_test_"));
        return new PaymentProviderInfoResponse(
            PaymentProvider.RAZORPAY,
            "Razorpay",
            true,
            isEnabled(),
            isConfigured(),
            simulated
                ? "UPI QR, UPI ID, Credit/Debit Cards & NetBanking (Razorpay Test API)"
                : "UPI QR, UPI ID, Credit/Debit Cards, NetBanking & Wallets",
            isTest ? "Test Mode" : "Secure Online"
        );
    }

    @Override
    public GatewayModels.GatewayOrderResult createOrder(Order order, Payment payment, String returnUrl) {
        ensureConfigured();

        if (isTestSimulationMode()) {
            String rzpTestOrderId = "order_test_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            String challengeToken = HmacUtil.hmacSha256Hex(
                order.getOrderNumber() + "|" + rzpTestOrderId,
                properties.getRazorpay().getTestSecret()
            );
            log.info("Initialized Razorpay Test API order {} for order {}", rzpTestOrderId, order.getOrderNumber());
            return new GatewayModels.GatewayOrderResult(
                rzpTestOrderId,
                challengeToken,
                "rzp_test_siyavastra",
                "test-simulated",
                false,
                "Razorpay Test API checkout initialized"
            );
        }

        long amountInPaise = order.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", amountInPaise);
        body.put("currency", order.getCurrency());
        body.put("receipt", order.getOrderNumber() + "-A" + payment.getAttemptNumber());
        body.put("notes", Map.of(
            "orderNumber", order.getOrderNumber(),
            "attempt", String.valueOf(payment.getAttemptNumber())
        ));

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, buildHeaders());
        String url = properties.getRazorpay().getBaseUrl() + "/orders";

        JsonNode response = retryHelper.executeWithRetry("Razorpay", "createOrder", () -> {
            ResponseEntity<JsonNode> res = restTemplate.exchange(url, HttpMethod.POST, entity, JsonNode.class);
            return res.getBody();
        });

        if (response == null || !response.hasNonNull("id")) {
            throw new PaymentException(
                HttpStatus.BAD_GATEWAY,
                "GATEWAY_INVALID_RESPONSE",
                "Razorpay returned an empty order response. Please retry.",
                true,
                "RETRY_PAYMENT"
            );
        }

        String rzpOrderId = response.get("id").asText();
        String keyId = properties.getRazorpay().getKeyId();
        String mode = keyId.startsWith("rzp_test_") ? "test" : "live";

        return new GatewayModels.GatewayOrderResult(
            rzpOrderId,
            null,
            keyId,
            mode,
            false,
            "Razorpay checkout initialized"
        );
    }

    @Override
    public GatewayModels.GatewayVerificationResult verifyPayment(Order order, Payment payment, VerifyPaymentRequest request) {
        ensureConfigured();

        if (request.getProviderPaymentId() == null || request.getProviderPaymentId().isBlank()
                || request.getProviderSignature() == null || request.getProviderSignature().isBlank()) {
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), BigDecimal.ZERO, order.getCurrency(),
                "Missing Razorpay payment ID or cryptographic signature"
            );
        }

        if (isTestSimulationMode()) {
            String expectedToken = HmacUtil.hmacSha256Hex(
                order.getOrderNumber() + "|" + payment.getProviderOrderId(),
                properties.getRazorpay().getTestSecret()
            );
            if (!payment.getProviderOrderId().equals(request.getProviderOrderId())
                    || !HmacUtil.secureEquals(expectedToken, request.getProviderSignature())) {
                log.warn("Razorpay Test API signature mismatch for order {}", order.getOrderNumber());
                return new GatewayModels.GatewayVerificationResult(
                    false, request.getProviderPaymentId(), BigDecimal.ZERO, order.getCurrency(),
                    "Razorpay Test signature verification failed"
                );
            }
            return new GatewayModels.GatewayVerificationResult(
                true, request.getProviderPaymentId(), order.getTotalAmount(), order.getCurrency(), null
            );
        }

        String payload = request.getProviderOrderId() + "|" + request.getProviderPaymentId();
        String expectedSig = HmacUtil.hmacSha256Hex(payload, properties.getRazorpay().getKeySecret());
        if (!HmacUtil.secureEquals(expectedSig, request.getProviderSignature())) {
            log.warn("Razorpay signature mismatch for order {}", order.getOrderNumber());
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), BigDecimal.ZERO, order.getCurrency(),
                "Razorpay signature verification failed"
            );
        }

        // Cross-check payment status & paid amount directly with Razorpay server
        String url = properties.getRazorpay().getBaseUrl() + "/payments/" + request.getProviderPaymentId();
        HttpEntity<Void> entity = new HttpEntity<>(buildHeaders());
        JsonNode paymentNode = retryHelper.executeWithRetry("Razorpay", "fetchPayment", () ->
            restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class).getBody()
        );

        if (paymentNode == null) {
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), BigDecimal.ZERO, order.getCurrency(),
                "Unable to confirm payment details with Razorpay"
            );
        }

        String status = paymentNode.path("status").asText("");
        String rzpOrder = paymentNode.path("order_id").asText("");
        long paidPaise = paymentNode.path("amount").asLong(0L);
        BigDecimal paidAmount = BigDecimal.valueOf(paidPaise).divide(BigDecimal.valueOf(100));
        String currency = paymentNode.path("currency").asText("INR");

        if (!request.getProviderOrderId().equals(rzpOrder)) {
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), paidAmount, currency,
                "Payment order mismatch with Razorpay"
            );
        }

        if (!"captured".equalsIgnoreCase(status) && !"authorized".equalsIgnoreCase(status)) {
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), paidAmount, currency,
                "Razorpay payment status is " + status
            );
        }

        if (paidAmount.compareTo(order.getTotalAmount()) != 0) {
            return new GatewayModels.GatewayVerificationResult(
                false, request.getProviderPaymentId(), paidAmount, currency,
                "Paid amount mismatch: expected " + order.getTotalAmount() + ", received " + paidAmount
            );
        }

        return new GatewayModels.GatewayVerificationResult(
            true, request.getProviderPaymentId(), paidAmount, currency, null
        );
    }

    @Override
    public GatewayModels.GatewayStatusResult fetchPaymentStatus(Order order, Payment payment) {
        if (!isConfigured() || payment.getProviderOrderId() == null || isTestSimulationMode()) {
            return new GatewayModels.GatewayStatusResult(PaymentStatus.PENDING, null, BigDecimal.ZERO, null);
        }

        String url = properties.getRazorpay().getBaseUrl() + "/orders/" + payment.getProviderOrderId() + "/payments";
        HttpEntity<Void> entity = new HttpEntity<>(buildHeaders());

        JsonNode res = retryHelper.executeWithRetry("Razorpay", "fetchOrderPayments", () ->
            restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class).getBody()
        );

        if (res != null && res.has("items") && res.get("items").isArray()) {
            for (JsonNode item : res.get("items")) {
                String st = item.path("status").asText("");
                String payId = item.path("id").asText(null);
                BigDecimal amt = BigDecimal.valueOf(item.path("amount").asLong(0L)).divide(BigDecimal.valueOf(100));
                if ("captured".equalsIgnoreCase(st) || "authorized".equalsIgnoreCase(st)) {
                    return new GatewayModels.GatewayStatusResult(PaymentStatus.SUCCESS, payId, amt, null);
                }
                if ("failed".equalsIgnoreCase(st)) {
                    String reason = item.path("error_description").asText("Payment failed");
                    return new GatewayModels.GatewayStatusResult(PaymentStatus.FAILED, payId, amt, reason);
                }
            }
        }
        return new GatewayModels.GatewayStatusResult(PaymentStatus.PENDING, null, BigDecimal.ZERO, null);
    }

    @Override
    public GatewayModels.GatewayWebhookEvent parseAndVerifyWebhook(String rawBody, Map<String, String> headers) {
        String webhookSecret = properties.getRazorpay().getWebhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank() || webhookSecret.contains("CHANGE_ME")) {
            webhookSecret = properties.getRazorpay().getKeySecret();
        }
        String sigHeader = getHeaderIgnoreCase(headers, "x-razorpay-signature");
        if (webhookSecret == null || webhookSecret.isBlank() || sigHeader == null
                || !HmacUtil.secureEquals(HmacUtil.hmacSha256Hex(rawBody, webhookSecret), sigHeader)) {
            return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "Invalid Razorpay webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String event = root.path("event").asText("");
            JsonNode entity = root.path("payload").path("payment").path("entity");
            String rzpOrderId = entity.path("order_id").asText(null);
            String rzpPaymentId = entity.path("id").asText(null);
            BigDecimal amount = BigDecimal.valueOf(entity.path("amount").asLong(0L)).divide(BigDecimal.valueOf(100));

            PaymentStatus resolved = switch (event) {
                case "payment.captured", "order.paid" -> PaymentStatus.SUCCESS;
                case "payment.failed" -> PaymentStatus.FAILED;
                default -> PaymentStatus.PENDING;
            };
            String failureReason = entity.path("error_description").asText(null);
            return new GatewayModels.GatewayWebhookEvent(true, event, rzpOrderId, rzpPaymentId, resolved, amount, failureReason);
        } catch (Exception ex) {
            return new GatewayModels.GatewayWebhookEvent(false, null, null, null, null, BigDecimal.ZERO, "Malformed Razorpay webhook payload");
        }
    }

    @Override
    public GatewayModels.GatewayRefundResult initiateRefund(Payment payment, BigDecimal amount, String reason) {
        if (!isConfigured() || payment.getProviderPaymentId() == null) {
            return new GatewayModels.GatewayRefundResult(false, null, "Razorpay not configured or payment ID missing");
        }
        if (isTestSimulationMode()) {
            return new GatewayModels.GatewayRefundResult(
                true,
                "rfnd_test_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 10),
                null
            );
        }

        try {
            long paise = amount.multiply(BigDecimal.valueOf(100)).longValueExact();
            Map<String, Object> body = Map.of(
                "amount", paise,
                "notes", Map.of("reason", reason != null ? reason : "Out of stock auto-refund")
            );
            String url = properties.getRazorpay().getBaseUrl() + "/payments/" + payment.getProviderPaymentId() + "/refund";
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, buildHeaders());
            JsonNode res = retryHelper.executeWithRetry("Razorpay", "initiateRefund", () ->
                restTemplate.exchange(url, HttpMethod.POST, entity, JsonNode.class).getBody()
            );
            String refundId = res != null ? res.path("id").asText(null) : null;
            return new GatewayModels.GatewayRefundResult(refundId != null, refundId, refundId == null ? "No refund ID returned" : null);
        } catch (Exception ex) {
            return new GatewayModels.GatewayRefundResult(false, null, ex.getMessage());
        }
    }

    private boolean isTestSimulationMode() {
        return !properties.getRazorpay().isLiveKeyConfigured() && properties.getRazorpay().isTestSimulation();
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new PaymentException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "GATEWAY_NOT_CONFIGURED",
                "Razorpay test credentials are not configured yet. Please add RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in .env or choose Cash on Delivery.",
                true,
                "SWITCH_PROVIDER"
            );
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String auth = properties.getRazorpay().getKeyId() + ":" + properties.getRazorpay().getKeySecret();
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + encodedAuth);
        return headers;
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
