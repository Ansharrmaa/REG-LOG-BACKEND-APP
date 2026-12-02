package com.auth.reglog.service.payment;

import com.auth.reglog.entity.*;
import com.auth.reglog.exception.PaymentException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.PaymentRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Handles atomic order confirmation, stock deduction, cart clearing,
 * and automatic refund initiation if stock runs out during payment.
 */
@Service
public class OrderFulfillmentService {

    private static final Logger log = LoggerFactory.getLogger(OrderFulfillmentService.class);

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final EmailService emailService;

    public OrderFulfillmentService(OrderRepository orderRepository,
                                   PaymentRepository paymentRepository,
                                   ProductRepository productRepository,
                                   CartItemRepository cartItemRepository,
                                   EmailService emailService) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
        this.emailService = emailService;
    }

    /**
     * Atomically deducts stock, updates order & payment statuses, and clears the user's cart.
     * Throws StockUnavailableException if stock was exhausted concurrently.
     */
    @Transactional(rollbackFor = Exception.class)
    public Order confirmPaidOrCodOrder(Long orderId, Long paymentId, String providerPaymentId, boolean isCod) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND",
                        "Order not found", false, "CONTACT_SUPPORT"));

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND",
                        "Payment attempt not found", false, "CONTACT_SUPPORT"));

        // Idempotency guard: if order was already finalized, return immediately
        if (order.getStatus() == OrderStatus.SUCCESS
                || order.getStatus() == OrderStatus.PAID
                || order.getStatus() == OrderStatus.CONFIRMED) {
            return order;
        }

        // Atomically deduct stock for every item
        for (OrderItem item : order.getItems()) {
            int updated = productRepository.deductStockAtomically(item.getProduct().getId(), item.getQuantity());
            if (updated == 0) {
                throw new StockUnavailableException(item.getProductName());
            }
        }

        if (isCod) {
            payment.setStatus(PaymentStatus.PENDING);
        } else {
            payment.setStatus(PaymentStatus.SUCCESS);
        }
        order.setStatus(OrderStatus.SUCCESS);
        order.setFulfillmentStatus(FulfillmentStatus.CONFIRMED);

        if (providerPaymentId != null && !providerPaymentId.isBlank()) {
            payment.setProviderPaymentId(providerPaymentId);
        }
        payment.setFailureReason(null);

        paymentRepository.save(payment);
        Order savedOrder = orderRepository.save(order);

        // Cart is cleared ONLY once payment succeeds or COD order is placed
        cartItemRepository.deleteAllByUserId(order.getUser().getId());

        emailService.sendOrderConfirmationEmail(savedOrder, payment);

        log.info("Order {} finalized successfully via {} (Status: {})",
                order.getOrderNumber(), payment.getProvider(), savedOrder.getStatus());
        return savedOrder;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPaymentFailed(Long orderId, Long paymentId, String reason) {
        Order savedOrder = orderRepository.findById(orderId).map(order -> {
            if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
                order.setStatus(OrderStatus.PAYMENT_FAILED);
                orderRepository.save(order);
            }
            if (order.getItems() != null) {
                order.getItems().size();
            }
            return order;
        }).orElse(null);

        Payment savedPayment = paymentRepository.findById(paymentId).map(payment -> {
            if (payment.getStatus() == PaymentStatus.INITIATED || payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(truncate(reason, 950));
                paymentRepository.save(payment);
            }
            return payment;
        }).orElse(null);

        if (savedOrder != null) {
            emailService.sendOrderPaymentFailedEmail(savedOrder, savedPayment, reason);
        }
    }

    /**
     * Separate transaction used when online payment succeeded, but stock ran out concurrently.
     * Triggers refund via the active gateway.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handlePostPaymentOutOfStock(Long orderId, Long paymentId, String providerPaymentId,
                                            PaymentGateway gateway, String missingProductName) {
        Order order = orderRepository.findById(orderId).orElse(null);
        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (order == null || payment == null) return;

        payment.setProviderPaymentId(providerPaymentId);
        payment.setStatus(PaymentStatus.REFUND_PENDING);
        payment.setFailureReason("Out of stock after payment for: " + missingProductName);
        order.setStatus(OrderStatus.REFUND_REQUIRED);

        GatewayModels.GatewayRefundResult refundResult = gateway.initiateRefund(
            payment, order.getTotalAmount(), "Item sold out concurrently: " + missingProductName
        );
        if (refundResult.initiated()) {
            payment.setStatus(PaymentStatus.REFUNDED);
            order.setStatus(OrderStatus.REFUNDED);
            log.info("Auto-refund initiated ({}) for order {}", refundResult.refundId(), order.getOrderNumber());
        } else {
            log.error("Auto-refund initiation pending/failed for order {}: {}",
                    order.getOrderNumber(), refundResult.failureReason());
        }

        paymentRepository.save(payment);
        orderRepository.save(order);
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static class StockUnavailableException extends RuntimeException {
        private final String productName;
        public StockUnavailableException(String productName) {
            super("Insufficient stock for " + productName);
            this.productName = productName;
        }
        public String getProductName() { return productName; }
    }
}
