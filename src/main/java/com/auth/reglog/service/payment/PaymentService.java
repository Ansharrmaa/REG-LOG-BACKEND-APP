package com.auth.reglog.service.payment;

import com.auth.reglog.config.PaymentProperties;
import com.auth.reglog.dto.request.*;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.PaymentInitiationResponse;
import com.auth.reglog.dto.response.PaymentProviderInfoResponse;
import com.auth.reglog.entity.*;
import com.auth.reglog.exception.PaymentException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.PaymentRepository;
import com.auth.reglog.service.CartService;
import com.auth.reglog.service.CouponService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Orchestrates multi-provider checkout, validations, retries, cryptographic verification,
 * webhook handling, and error recovery.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentProperties properties;
    private final PaymentGatewayFactory gatewayFactory;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderFulfillmentService fulfillmentService;
    private final OrderService orderService;
    private final CouponService couponService;

    public PaymentService(PaymentProperties properties,
                          PaymentGatewayFactory gatewayFactory,
                          OrderRepository orderRepository,
                          PaymentRepository paymentRepository,
                          CartItemRepository cartItemRepository,
                          OrderFulfillmentService fulfillmentService,
                          OrderService orderService,
                          CouponService couponService) {
        this.properties = properties;
        this.gatewayFactory = gatewayFactory;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.cartItemRepository = cartItemRepository;
        this.fulfillmentService = fulfillmentService;
        this.orderService = orderService;
        this.couponService = couponService;
    }

    public List<PaymentProviderInfoResponse> getEnabledProviders() {
        return gatewayFactory.listEnabledProviders();
    }

    /**
     * Step 1: Validates cart, stock, & shipping address, computes total strictly from DB,
     * creates Order + initial Payment record, and initializes selected gateway.
     */
    public PaymentInitiationResponse initiatePayment(User user, InitiatePaymentRequest request) {
        // Idempotency replay protection
        Optional<Payment> existingPaymentOpt = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingPaymentOpt.isPresent()) {
            Payment existing = existingPaymentOpt.get();
            if (!existing.getUser().getId().equals(user.getId())) {
                throw new PaymentException(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                        "Invalid idempotency key", false, "REFRESH_PAGE");
            }
            if (existing.getStatus() == PaymentStatus.INITIATED || existing.getStatus() == PaymentStatus.SUCCESS
                    || isOrderFinalized(existing.getOrder())) {
                return buildInitiationFromExisting(existing);
            }
        }

        List<CartItem> cartItems = cartItemRepository.findByUserOrderByCreatedAtDesc(user);
        if (cartItems.isEmpty()) {
            throw new PaymentException(
                HttpStatus.BAD_REQUEST,
                "CART_EMPTY",
                "Your shopping bag is empty. Add items before checking out.",
                false,
                "RETURN_TO_SHOP"
            );
        }

        // Validate live stock & compute totals purely on the backend
        BigDecimal subtotal = BigDecimal.ZERO;
        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setUser(user);
        order.setCurrency("INR");
        order.setStatus(OrderStatus.PAYMENT_PENDING);
        order.setMaxRetries(properties.getMaxRetries());
        order.setExpiresAt(Instant.now().plus(properties.getOrderExpiryMinutes(), ChronoUnit.MINUTES));

        applyShippingAddress(order, request.getShippingAddress());

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            int qty = cartItem.getQuantity();
            if (qty <= 0 || qty > product.getStock()) {
                throw new PaymentException(
                    HttpStatus.CONFLICT,
                    "INSUFFICIENT_STOCK",
                    "Requested quantity (" + qty + ") for '" + product.getName()
                        + "' exceeds available stock (" + product.getStock() + ").",
                    false,
                    "RETURN_TO_CART"
                );
            }

            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(qty));
            subtotal = subtotal.add(itemTotal);

            OrderItem oi = new OrderItem();
            oi.setProduct(product);
            oi.setProductName(product.getName());
            oi.setUnitPrice(product.getPrice());
            oi.setQuantity(qty);
            oi.setItemTotal(itemTotal);
            oi.setCustomizationNote(cartItem.getCustomizationNote());
            if (product.getImages() != null && !product.getImages().isEmpty()) {
                oi.setFirstImageUrl(product.getImages().get(0).getImageUrl());
            }
            order.addItem(oi);
        }

        BigDecimal shippingFee = CartService.calculateShipping(subtotal);
        BigDecimal discountAmount = BigDecimal.ZERO;
        String appliedCouponCode = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            CouponService.CouponEvaluation couponEval = couponService.evaluateCoupon(request.getCouponCode(), subtotal);
            discountAmount = couponEval.discountAmount();
            appliedCouponCode = couponEval.code();
        }
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setCouponCode(appliedCouponCode);
        order.setDiscountAmount(discountAmount);
        order.setTotalAmount(subtotal.subtract(discountAmount).max(BigDecimal.ZERO).add(shippingFee));

        // Verify gateway is enabled & ready before persisting order
        PaymentGateway gateway = gatewayFactory.getGateway(request.getProvider());

        Order savedOrder = orderRepository.save(order);
        return executeGatewayAttempt(savedOrder, gateway, request.getIdempotencyKey(), request.getReturnUrl(), 1);
    }

    /**
     * Layer-2 User-Initiated Retry: Retries an unpaid/failed order with the same or a switched gateway.
     */
    public PaymentInitiationResponse retryPayment(User user, RetryPaymentRequest request) {
        Optional<Payment> existingPaymentOpt = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingPaymentOpt.isPresent()) {
            Payment existing = existingPaymentOpt.get();
            if (!existing.getUser().getId().equals(user.getId())) {
                throw new PaymentException(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                        "Invalid idempotency key", false, "REFRESH_PAGE");
            }
            if (existing.getStatus() == PaymentStatus.INITIATED || existing.getStatus() == PaymentStatus.SUCCESS
                    || isOrderFinalized(existing.getOrder())) {
                return buildInitiationFromExisting(existing);
            }
        }

        Order order = orderRepository.findByOrderNumberAndUser(request.getOrderNumber(), user)
                .orElseThrow(() -> new PaymentException(
                    HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND",
                    "Order not found: " + request.getOrderNumber(), false, "RETURN_TO_CART"
                ));

        if (isOrderFinalized(order)) {
            throw new PaymentException(
                HttpStatus.CONFLICT,
                "PAYMENT_ALREADY_COMPLETED",
                "This order has already been paid and confirmed.",
                false,
                "VIEW_ORDER",
                order.getOrderNumber(),
                0
            );
        }

        if (order.getExpiresAt().isBefore(Instant.now()) || order.getStatus() == OrderStatus.EXPIRED) {
            order.setStatus(OrderStatus.EXPIRED);
            orderRepository.save(order);
            throw new PaymentException(
                HttpStatus.BAD_REQUEST,
                "ORDER_EXPIRED",
                "Your checkout session expired. Please start a fresh checkout from your cart.",
                false,
                "RETURN_TO_CART",
                order.getOrderNumber(),
                0
            );
        }

        if (order.getRetryCount() >= order.getMaxRetries()) {
            throw new PaymentException(
                HttpStatus.TOO_MANY_REQUESTS,
                "MAX_RETRIES_EXCEEDED",
                "Maximum payment retry limit (" + order.getMaxRetries() + ") reached for this order.",
                false,
                "RETURN_TO_CART",
                order.getOrderNumber(),
                0
            );
        }

        // Re-validate live stock before retrying payment
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            if (item.getQuantity() > product.getStock()) {
                throw new PaymentException(
                    HttpStatus.CONFLICT,
                    "INSUFFICIENT_STOCK",
                    "Item '" + item.getProductName() + "' now has only " + product.getStock() + " units left.",
                    false,
                    "RETURN_TO_CART",
                    order.getOrderNumber(),
                    0
                );
            }
        }

        // Mark older unfinished attempts on this order as ABANDONED
        List<Payment> previousAttempts = paymentRepository.findByOrderOrderByAttemptNumberDesc(order);
        for (Payment prev : previousAttempts) {
            if (prev.getStatus() == PaymentStatus.INITIATED) {
                prev.setStatus(PaymentStatus.ABANDONED);
                prev.setFailureReason("Superseded by retry attempt");
                paymentRepository.save(prev);
            }
        }

        int nextAttempt = previousAttempts.isEmpty() ? 1 : previousAttempts.get(0).getAttemptNumber() + 1;
        order.setRetryCount(order.getRetryCount() + 1);
        order.setStatus(OrderStatus.PAYMENT_PENDING);
        Order savedOrder = orderRepository.save(order);

        PaymentGateway gateway = gatewayFactory.getGateway(request.getProvider());
        return executeGatewayAttempt(savedOrder, gateway, request.getIdempotencyKey(), request.getReturnUrl(), nextAttempt);
    }

    /**
     * Step 3: Verifies cryptographic signatures / gateway payment status,
     * confirms order, atomically deducts stock, and clears cart.
     */
    public OrderResponse verifyPayment(User user, VerifyPaymentRequest request) {
        Order order = orderRepository.findByOrderNumberAndUser(request.getOrderNumber(), user)
                .orElseThrow(() -> new PaymentException(
                    HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND",
                    "Order not found: " + request.getOrderNumber(), false, "VIEW_ORDERS"
                ));

        if (isOrderFinalized(order)) {
            return orderService.toOrderResponse(order);
        }

        Payment payment = paymentRepository.findByProviderAndProviderOrderId(request.getProvider(), request.getProviderOrderId())
                .filter(p -> p.getOrder().getId().equals(order.getId()))
                .orElseThrow(() -> new PaymentException(
                    HttpStatus.BAD_REQUEST, "PAYMENT_ATTEMPT_NOT_FOUND",
                    "Matching payment session not found for order " + order.getOrderNumber(),
                    true, "RETRY_OR_SWITCH_PROVIDER", order.getOrderNumber(),
                    Math.max(0, order.getMaxRetries() - order.getRetryCount())
                ));

        PaymentGateway gateway = gatewayFactory.getGateway(request.getProvider());
        GatewayModels.GatewayVerificationResult verification = gateway.verifyPayment(order, payment, request);

        if (!verification.verified()) {
            fulfillmentService.markPaymentFailed(order.getId(), payment.getId(), verification.failureReason());
            int remaining = Math.max(0, order.getMaxRetries() - order.getRetryCount());
            throw new PaymentException(
                HttpStatus.BAD_REQUEST,
                "PAYMENT_VERIFICATION_FAILED",
                verification.failureReason() != null ? verification.failureReason() : "Payment verification failed.",
                remaining > 0,
                remaining > 0 ? "RETRY_OR_SWITCH_PROVIDER" : "RETURN_TO_CART",
                order.getOrderNumber(),
                remaining
            );
        }

        payment.setProviderSignature(request.getProviderSignature());
        paymentRepository.save(payment);

        try {
            Order confirmedOrder = fulfillmentService.confirmPaidOrCodOrder(
                order.getId(), payment.getId(), verification.providerPaymentId(), false
            );
            return orderService.toOrderResponse(confirmedOrder);
        } catch (OrderFulfillmentService.StockUnavailableException ex) {
            fulfillmentService.handlePostPaymentOutOfStock(
                order.getId(), payment.getId(), verification.providerPaymentId(), gateway, ex.getProductName()
            );
            throw new PaymentException(
                HttpStatus.CONFLICT,
                "OUT_OF_STOCK_AFTER_PAYMENT",
                "'" + ex.getProductName() + "' sold out just before your payment settled. A full automatic refund has been initiated.",
                false,
                "RETURN_TO_CART",
                order.getOrderNumber(),
                0
            );
        }
    }

    /**
     * Records a client-side cancellation or failure so retry counts and audit history stay accurate,
     * while keeping the user's cart intact.
     */
    public OrderResponse recordPaymentFailure(User user, FailPaymentRequest request) {
        Order order = orderRepository.findByOrderNumberAndUser(request.getOrderNumber(), user)
                .orElseThrow(() -> new PaymentException(
                    HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND",
                    "Order not found", false, "RETURN_TO_CART"
                ));

        if (isOrderFinalized(order)) {
            return orderService.toOrderResponse(order);
        }

        List<Payment> attempts = paymentRepository.findByOrderOrderByAttemptNumberDesc(order);
        attempts.stream()
                .filter(p -> request.getProviderOrderId() == null
                        || request.getProviderOrderId().equals(p.getProviderOrderId()))
                .findFirst()
                .ifPresent(p -> fulfillmentService.markPaymentFailed(
                    order.getId(), p.getId(),
                    request.getReason() != null ? request.getReason() : "Payment cancelled or failed at checkout"
                ));

        Order refreshed = orderRepository.findById(order.getId()).orElse(order);
        return orderService.toOrderResponse(refreshed);
    }

    /**
     * Layer-3 Async Webhook Handler: Cryptographically verifies provider callbacks and reconciles orders idempotently.
     */
    public void handleWebhook(PaymentProvider provider, String rawBody, Map<String, String> headers) {
        PaymentGateway gateway = gatewayFactory.getGateway(provider);
        GatewayModels.GatewayWebhookEvent event = gateway.parseAndVerifyWebhook(rawBody, headers);

        if (!event.signatureValid()) {
            log.warn("Rejected invalid webhook signature for provider {}: {}", provider, event.failureReason());
            throw new PaymentException(HttpStatus.BAD_REQUEST, "SIGNATURE_VERIFICATION_FAILED",
                    "Invalid webhook signature", false, "NONE");
        }

        if (event.providerOrderId() == null) {
            return;
        }

        Optional<Payment> paymentOpt = paymentRepository.findByProviderAndProviderOrderId(provider, event.providerOrderId());
        if (paymentOpt.isEmpty()) {
            log.warn("Webhook received for unknown {} order: {}", provider, event.providerOrderId());
            return;
        }

        Payment payment = paymentOpt.get();
        Order order = payment.getOrder();

        if (isOrderFinalized(order)) {
            return; // Idempotent: already confirmed
        }

        if (event.resolvedStatus() == PaymentStatus.SUCCESS) {
            if (event.amount() != null && event.amount().compareTo(BigDecimal.ZERO) > 0
                    && event.amount().compareTo(order.getTotalAmount()) != 0) {
                log.error("Webhook amount mismatch for order {}: expected {}, got {}",
                        order.getOrderNumber(), order.getTotalAmount(), event.amount());
                return;
            }
            try {
                fulfillmentService.confirmPaidOrCodOrder(order.getId(), payment.getId(), event.providerPaymentId(), false);
            } catch (OrderFulfillmentService.StockUnavailableException ex) {
                fulfillmentService.handlePostPaymentOutOfStock(
                    order.getId(), payment.getId(), event.providerPaymentId(), gateway, ex.getProductName()
                );
            }
        } else if (event.resolvedStatus() == PaymentStatus.FAILED) {
            fulfillmentService.markPaymentFailed(order.getId(), payment.getId(), event.failureReason());
        }
    }

    /**
     * Reconciles a stuck online payment directly with its gateway (used by Layer-3 Scheduler).
     */
    public void reconcilePayment(Payment payment) {
        Order order = payment.getOrder();
        if (isOrderFinalized(order)) {
            return;
        }
        PaymentGateway gateway = gatewayFactory.getGateway(payment.getProvider());
        GatewayModels.GatewayStatusResult statusResult = gateway.fetchPaymentStatus(order, payment);

        if (statusResult.status() == PaymentStatus.SUCCESS
                && statusResult.paidAmount().compareTo(order.getTotalAmount()) == 0) {
            try {
                fulfillmentService.confirmPaidOrCodOrder(
                    order.getId(), payment.getId(), statusResult.providerPaymentId(), false
                );
                log.info("Reconciliation recovered successful payment for order {}", order.getOrderNumber());
            } catch (OrderFulfillmentService.StockUnavailableException ex) {
                fulfillmentService.handlePostPaymentOutOfStock(
                    order.getId(), payment.getId(), statusResult.providerPaymentId(), gateway, ex.getProductName()
                );
            }
        } else if (statusResult.status() == PaymentStatus.FAILED) {
            fulfillmentService.markPaymentFailed(order.getId(), payment.getId(), statusResult.failureReason());
        }
    }

    private PaymentInitiationResponse executeGatewayAttempt(Order order, PaymentGateway gateway,
                                                            String idempotencyKey, String returnUrl, int attemptNumber) {
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setUser(order.getUser());
        payment.setProvider(gateway.getProvider());
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency(order.getCurrency());
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setAttemptNumber(attemptNumber);
        payment.setIdempotencyKey(idempotencyKey);

        GatewayModels.GatewayOrderResult gwResult;
        try {
            gwResult = gateway.createOrder(order, payment, returnUrl);
        } catch (PaymentException ex) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(ex.getMessage());
            paymentRepository.save(payment);
            int remaining = Math.max(0, order.getMaxRetries() - order.getRetryCount());
            throw new PaymentException(
                ex.getStatus(),
                ex.getErrorCode(),
                ex.getMessage(),
                ex.isRetryable() && remaining > 0,
                ex.getSuggestedAction(),
                order.getOrderNumber(),
                remaining
            );
        }

        payment.setProviderOrderId(gwResult.providerOrderId());
        Payment savedPayment = paymentRepository.save(payment);

        // If COD (instant confirmation), deduct stock atomically and clear cart now
        if (gwResult.instantConfirmed()) {
            try {
                order = fulfillmentService.confirmPaidOrCodOrder(
                    order.getId(), savedPayment.getId(), gwResult.providerOrderId(), true
                );
            } catch (OrderFulfillmentService.StockUnavailableException ex) {
                fulfillmentService.markPaymentFailed(order.getId(), savedPayment.getId(), ex.getMessage());
                throw new PaymentException(
                    HttpStatus.CONFLICT,
                    "INSUFFICIENT_STOCK",
                    "Item '" + ex.getProductName() + "' is no longer available in requested quantity.",
                    false,
                    "RETURN_TO_CART",
                    order.getOrderNumber(),
                    0
                );
            }
        }

        PaymentInitiationResponse res = new PaymentInitiationResponse();
        res.setOrderNumber(order.getOrderNumber());
        res.setOrderStatus(order.getStatus());
        res.setProvider(gateway.getProvider());
        res.setAmount(order.getTotalAmount());
        res.setCurrency(order.getCurrency());
        res.setAttemptNumber(attemptNumber);
        res.setMaxRetries(order.getMaxRetries());
        res.setProviderOrderId(gwResult.providerOrderId());
        res.setPaymentSessionId(gwResult.paymentSessionId());
        res.setPublicKey(gwResult.publicKey());
        res.setMode(gwResult.mode());
        res.setInstantConfirmed(gwResult.instantConfirmed());
        res.setMessage(gwResult.message());
        return res;
    }

    private PaymentInitiationResponse buildInitiationFromExisting(Payment existing) {
        Order order = existing.getOrder();
        PaymentInitiationResponse res = new PaymentInitiationResponse();
        res.setOrderNumber(order.getOrderNumber());
        res.setOrderStatus(order.getStatus());
        res.setProvider(existing.getProvider());
        res.setAmount(existing.getAmount());
        res.setCurrency(existing.getCurrency());
        res.setAttemptNumber(existing.getAttemptNumber());
        res.setMaxRetries(order.getMaxRetries());
        res.setProviderOrderId(existing.getProviderOrderId());
        res.setInstantConfirmed(isOrderFinalized(order));
        res.setMessage("Resumed existing payment session");
        return res;
    }

    private boolean isOrderFinalized(Order order) {
        OrderStatus st = order.getStatus();
        return st == OrderStatus.SUCCESS || st == OrderStatus.PAID || st == OrderStatus.CONFIRMED;
    }

    private void applyShippingAddress(Order order, ShippingAddressRequest addr) {
        order.setShippingName(addr.getFullName().trim());
        order.setShippingPhone(addr.getPhone().trim());
        order.setAddressLine1(addr.getAddressLine1().trim());
        order.setAddressLine2(addr.getAddressLine2() != null ? addr.getAddressLine2().trim() : null);
        order.setCity(addr.getCity().trim());
        order.setState(addr.getState().trim());
        order.setPostalCode(addr.getPostalCode().trim());
        order.setCountry(addr.getCountry() != null && !addr.getCountry().isBlank() ? addr.getCountry().trim() : "India");
    }
}
