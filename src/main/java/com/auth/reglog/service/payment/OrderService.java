package com.auth.reglog.service.payment;

import com.auth.reglog.dto.response.OrderItemResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.OrdersListResponse;
import com.auth.reglog.dto.response.PaymentAttemptResponse;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.PaymentException;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    private static final List<OrderStatus> SUCCESSFUL_STATUSES = List.of(
        OrderStatus.SUCCESS, OrderStatus.PAID, OrderStatus.CONFIRMED
    );

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(OrderRepository orderRepository, PaymentRepository paymentRepository) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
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
