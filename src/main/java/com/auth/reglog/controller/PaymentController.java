package com.auth.reglog.controller;

import com.auth.reglog.dto.request.FailPaymentRequest;
import com.auth.reglog.dto.request.InitiatePaymentRequest;
import com.auth.reglog.dto.request.RetryPaymentRequest;
import com.auth.reglog.dto.request.VerifyPaymentRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.PaymentInitiationResponse;
import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.PaymentProvider;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.payment.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/providers")
    public ResponseEntity<ApiResponse> getProviders(HttpServletRequest request) {
        getAuthenticatedUser(request);
        List<PaymentProviderInfoResponse> providers = paymentService.getEnabledProviders();
        return ResponseEntity.ok(ApiResponse.of("Payment providers fetched", providers));
    }

    @PostMapping("/initiate")
    public ResponseEntity<ApiResponse> initiatePayment(
            @Valid @RequestBody InitiatePaymentRequest payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        PaymentInitiationResponse res = paymentService.initiatePayment(user, payload);
        return ResponseEntity.ok(ApiResponse.of("Payment initiated", res));
    }

    @PostMapping("/retry")
    public ResponseEntity<ApiResponse> retryPayment(
            @Valid @RequestBody RetryPaymentRequest payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        PaymentInitiationResponse res = paymentService.retryPayment(user, payload);
        return ResponseEntity.ok(ApiResponse.of("Payment retry initiated", res));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        OrderResponse order = paymentService.verifyPayment(user, payload);
        return ResponseEntity.ok(ApiResponse.of("Payment verified and order confirmed", order));
    }

    @PostMapping("/fail")
    public ResponseEntity<ApiResponse> recordFailure(
            @Valid @RequestBody FailPaymentRequest payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        OrderResponse order = paymentService.recordPaymentFailure(user, payload);
        return ResponseEntity.ok(ApiResponse.of("Payment attempt status updated", order));
    }

    /**
     * Public webhook endpoint (whitelisted in AuthenticationFilter; verified cryptographically via signature).
     */
    @PostMapping("/webhook/{provider}")
    public ResponseEntity<Map<String, String>> webhook(
            @PathVariable("provider") String providerName,
            @RequestBody String rawBody,
            @RequestHeader Map<String, String> headers
    ) {
        PaymentProvider provider;
        try {
            provider = PaymentProvider.valueOf(providerName.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Unknown payment provider"));
        }
        paymentService.handleWebhook(provider, rawBody, headers);
        return ResponseEntity.ok(Map.of("status", "processed"));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            if (user.getRole() == com.auth.reglog.entity.Role.ADMIN) {
                throw new AuthException(
                        HttpStatus.FORBIDDEN,
                        "Administrator accounts cannot initiate payments or place customer orders. Return to the Admin Dashboard."
                );
            }
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
