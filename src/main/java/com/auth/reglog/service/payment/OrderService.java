package com.auth.reglog.service.payment;

import com.auth.reglog.dto.response.OrderItemResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.OrdersListResponse;
import com.auth.reglog.dto.response.PaymentAttemptResponse;
import com.auth.reglog.entity.FulfillmentStatus;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderItem;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.PaymentException;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.PaymentRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private static final List<OrderStatus> SUCCESSFUL_STATUSES = List.of(
        OrderStatus.SUCCESS, OrderStatus.PAID, OrderStatus.CONFIRMED, OrderStatus.CANCELLED
    );

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ProductRepository productRepository;
    private final EmailService emailService;

    public OrderService(OrderRepository orderRepository,
                        PaymentRepository paymentRepository,
                        ProductRepository productRepository,
                        EmailService emailService) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.productRepository = productRepository;
        this.emailService = emailService;
    }

    /**
     * Loads the logged-in customer's SUCCESS orders (newest first) with items and product details efficiently.
     */
    @Transactional(readOnly = true)
    public OrdersListResponse getSuccessfulOrdersForUser(User user) {
        List<Order> orders = orderRepository.findOrdersWithItemsByUserAndStatuses(user, SUCCESSFUL_STATUSES);
        List<OrderResponse> orderDtos = orders.stream()
                .map(this::toOrderSummaryResponse)
                .toList();
        return new OrdersListResponse(user.getUsername(), orderDtos);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new PaymentException(
                    HttpStatus.NOT_FOUND,
                    "ORDER_NOT_FOUND",
                    "Order not found: " + orderNumber,
                    false,
                    "VIEW_ORDERS"
                ));
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new PaymentException(
                        HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found: " + orderNumber, false, "VIEW_ORDERS"
                ));

        FulfillmentStatus stage = order.getFulfillmentStatus() != null
                ? order.getFulfillmentStatus()
                : FulfillmentStatus.CONFIRMED;

        if (order.getStatus() == OrderStatus.CANCELLED || stage == FulfillmentStatus.CANCELLED) {
            throw new PaymentException(
                    HttpStatus.BAD_REQUEST, "ALREADY_CANCELLED", "Order #" + orderNumber + " is already cancelled.", false, "VIEW_ORDERS"
            );
        }

        if (stage == FulfillmentStatus.SHIPPED || stage == FulfillmentStatus.DELIVERED) {
            throw new PaymentException(
                    HttpStatus.BAD_REQUEST,
                    "CANCELLATION_WINDOW_CLOSED",
                    "Order #" + orderNumber + " has already been " + stage.name().toLowerCase() + " and cannot be cancelled online.",
                    false,
                    "CONTACT_SUPPORT"
            );
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setFulfillmentStatus(FulfillmentStatus.CANCELLED);
        order.setCancelledAt(Instant.now());

        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                productRepository.restoreStockAtomically(item.getProduct().getId(), item.getQuantity());
            }
        }

        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(
                saved,
                "Order Cancelled",
                "Your order #" + saved.getOrderNumber() + " has been cancelled upon your request. Any online payment is queued for automatic refund."
        );
        return toOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public Order getOrderForInvoice(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new PaymentException(
                        HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found: " + orderNumber, false, "VIEW_ORDERS"
                ));
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING || order.getStatus() == OrderStatus.PAYMENT_FAILED) {
            throw new PaymentException(
                    HttpStatus.BAD_REQUEST, "INVOICE_UNAVAILABLE", "Tax invoice is generated after payment confirmation.", false, "COMPLETE_PAYMENT"
            );
        }
        return order;
    }

    @Transactional
    public OrderResponse updateFulfillmentStatus(String orderNumber, FulfillmentStatus target) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new PaymentException(
                        HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found: " + orderNumber, false, "VIEW_ORDERS"
                ));

        order.setFulfillmentStatus(target);
        Instant now = Instant.now();
        switch (target) {
            case PACKED -> {
                if (order.getPackedAt() == null) order.setPackedAt(now);
            }
            case SHIPPED -> {
                if (order.getPackedAt() == null) order.setPackedAt(now);
                if (order.getShippedAt() == null) order.setShippedAt(now);
            }
            case DELIVERED -> {
                if (order.getPackedAt() == null) order.setPackedAt(now);
                if (order.getShippedAt() == null) order.setShippedAt(now);
                if (order.getDeliveredAt() == null) order.setDeliveredAt(now);
            }
            case CANCELLED -> {
                order.setStatus(OrderStatus.CANCELLED);
                if (order.getCancelledAt() == null) order.setCancelledAt(now);
            }
            default -> {}
        }

        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(
                saved,
                "Shipment Update: " + target.name(),
                "Your Siya Vastra order #" + saved.getOrderNumber() + " is now " + target.name() + "."
        );
        return toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse updateOrderTracking(String orderNumber, String courierName, String trackingNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new PaymentException(
                        HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found: " + orderNumber, false, "VIEW_ORDERS"
                ));
        order.setCourierName(courierName != null && !courierName.isBlank() ? courierName.trim() : null);
        order.setTrackingNumber(trackingNumber != null && !trackingNumber.isBlank() ? trackingNumber.trim() : null);
        if (order.getTrackingNumber() != null && (order.getFulfillmentStatus() == null
                || order.getFulfillmentStatus() == FulfillmentStatus.CONFIRMED
                || order.getFulfillmentStatus() == FulfillmentStatus.PACKED)) {
            order.setFulfillmentStatus(FulfillmentStatus.SHIPPED);
            Instant now = Instant.now();
            if (order.getPackedAt() == null) order.setPackedAt(now);
            if (order.getShippedAt() == null) order.setShippedAt(now);
        }
        Order saved = orderRepository.save(order);
        if (saved.getTrackingNumber() != null) {
            emailService.sendOrderStatusUpdateEmail(
                    saved,
                    "Dispatched with Tracking",
                    "Your order #" + saved.getOrderNumber() + " has been dispatched via "
                            + (saved.getCourierName() != null ? saved.getCourierName() : "Courier")
                            + " (AWB: " + saved.getTrackingNumber() + ")."
            );
        }
        return toOrderResponse(saved);
    }

    @Transactional
    public OrderResponse processOrderRefund(String orderNumber, String refundStatus, String refundReason) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new PaymentException(
                        HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found: " + orderNumber, false, "VIEW_ORDERS"
                ));
        String normalized = refundStatus != null ? refundStatus.trim().toUpperCase(java.util.Locale.ROOT) : "NONE";
        order.setRefundStatus(normalized);
        order.setRefundReason(refundReason != null && !refundReason.isBlank() ? refundReason.trim() : null);
        if ("REFUNDED".equals(normalized)) {
            order.setStatus(OrderStatus.REFUNDED);
            order.setFulfillmentStatus(FulfillmentStatus.CANCELLED);
            if (order.getCancelledAt() == null) order.setCancelledAt(Instant.now());
        } else if ("REQUESTED".equals(normalized) || "APPROVED".equals(normalized)) {
            order.setStatus(OrderStatus.REFUND_REQUIRED);
        }
        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(
                saved,
                "Return / Refund Update: " + normalized,
                "Your Siya Vastra order #" + saved.getOrderNumber() + " refund status is now " + normalized
                        + (saved.getRefundReason() != null ? " (" + saved.getRefundReason() + ")." : ".")
        );
        return toOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getRecentOrdersForAdmin() {
        return orderRepository.findAllOrdersWithItemsByStatuses(SUCCESSFUL_STATUSES)
                .stream()
                .limit(30)
                .map(this::toOrderResponse)
                .toList();
    }

    public OrderResponse toOrderSummaryResponse(Order order) {
        OrderResponse dto = buildBaseOrderDto(order);
        dto.setItems(mapItems(order));
        return dto;
    }

    public OrderResponse toOrderResponse(Order order) {
        OrderResponse dto = buildBaseOrderDto(order);
        dto.setItems(mapItems(order));

        List<PaymentAttemptResponse> attemptDtos = paymentRepository.findByOrderOrderByAttemptNumberDesc(order)
                .stream()
                .map(this::toAttemptResponse)
                .toList();
        dto.setPaymentAttempts(attemptDtos);

        return dto;
    }

    private OrderResponse buildBaseOrderDto(Order order) {
        OrderResponse dto = new OrderResponse();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setDate(order.getCreatedAt());
        dto.setStatus(order.getStatus());
        FulfillmentStatus effectiveFulfillment = order.getFulfillmentStatus();
        if (effectiveFulfillment == null) {
            effectiveFulfillment = order.getStatus() == OrderStatus.CANCELLED
                    ? FulfillmentStatus.CANCELLED
                    : FulfillmentStatus.CONFIRMED;
        }
        dto.setFulfillmentStatus(effectiveFulfillment);
        boolean canCancel = order.getStatus() != OrderStatus.CANCELLED
                && (effectiveFulfillment == FulfillmentStatus.CONFIRMED || effectiveFulfillment == FulfillmentStatus.PACKED);
        dto.setCancellable(canCancel);
        dto.setPackedAt(order.getPackedAt());
        dto.setShippedAt(order.getShippedAt());
        dto.setDeliveredAt(order.getDeliveredAt());
        dto.setCancelledAt(order.getCancelledAt());
        dto.setCourierName(order.getCourierName());
        dto.setTrackingNumber(order.getTrackingNumber());
        dto.setRefundStatus(order.getRefundStatus());
        dto.setRefundReason(order.getRefundReason());
        dto.setSubtotal(order.getSubtotal());
        dto.setShippingFee(order.getShippingFee());
        dto.setCouponCode(order.getCouponCode());
        dto.setDiscountAmount(order.getDiscountAmount() != null ? order.getDiscountAmount() : java.math.BigDecimal.ZERO);
        dto.setTotalAmount(order.getTotalAmount());
        dto.setCurrency(order.getCurrency());

        dto.setShippingName(order.getShippingName());
        dto.setShippingPhone(order.getShippingPhone());
        dto.setAddressLine1(order.getAddressLine1());
        dto.setAddressLine2(order.getAddressLine2());
        dto.setCity(order.getCity());
        dto.setState(order.getState());
        dto.setPostalCode(order.getPostalCode());
        dto.setCountry(order.getCountry());

        dto.setRetryCount(order.getRetryCount());
        dto.setMaxRetries(order.getMaxRetries());
        dto.setExpiresAt(order.getExpiresAt());
        dto.setCreatedAt(order.getCreatedAt());
        return dto;
    }

    private List<OrderItemResponse> mapItems(Order order) {
        return order.getItems().stream()
                .map(i -> {
                    String description = i.getProduct() != null ? i.getProduct().getDescription() : "";
                    String imageUrl = i.getFirstImageUrl();
                    if ((imageUrl == null || imageUrl.isBlank())
                            && i.getProduct() != null
                            && i.getProduct().getImages() != null
                            && !i.getProduct().getImages().isEmpty()) {
                        imageUrl = i.getProduct().getImages().get(0).getImageUrl();
                    }
                    // Strictly take unitPrice from OrderItem snapshot (never live Product price)
                    return new OrderItemResponse(
                        i.getProduct() != null ? i.getProduct().getId() : null,
                        i.getProductName(),
                        description,
                        imageUrl,
                        i.getUnitPrice(),
                        i.getQuantity(),
                        i.getItemTotal(),
                        i.getCustomizationNote()
                    );
                })
                .toList();
    }

    private PaymentAttemptResponse toAttemptResponse(Payment p) {
        PaymentAttemptResponse dto = new PaymentAttemptResponse();
        dto.setAttemptNumber(p.getAttemptNumber());
        dto.setProvider(p.getProvider());
        dto.setStatus(p.getStatus());
        dto.setAmount(p.getAmount());
        dto.setProviderOrderId(p.getProviderOrderId());
        dto.setProviderPaymentId(p.getProviderPaymentId());
        dto.setFailureReason(p.getFailureReason());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }
}
