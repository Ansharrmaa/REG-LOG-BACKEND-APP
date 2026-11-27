package com.auth.reglog.service.payment;

import com.auth.reglog.dto.response.OrderItemResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.PaymentAttemptResponse;
import com.auth.reglog.entity.Order;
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

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(OrderRepository orderRepository, PaymentRepository paymentRepository) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getUserOrders(User user) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toOrderResponse)
                .toList();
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

    public OrderResponse toOrderResponse(Order order) {
        OrderResponse dto = new OrderResponse();
        dto.setOrderNumber(order.getOrderNumber());
        dto.setStatus(order.getStatus());
        dto.setSubtotal(order.getSubtotal());
        dto.setShippingFee(order.getShippingFee());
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

        List<OrderItemResponse> itemDtos = order.getItems().stream()
                .map(i -> new OrderItemResponse(
                    i.getProduct().getId(),
                    i.getProductName(),
                    i.getFirstImageUrl(),
                    i.getUnitPrice(),
                    i.getQuantity(),
                    i.getItemTotal()
                ))
                .toList();
        dto.setItems(itemDtos);

        List<PaymentAttemptResponse> attemptDtos = paymentRepository.findByOrderOrderByAttemptNumberDesc(order)
                .stream()
                .map(this::toAttemptResponse)
                .toList();
        dto.setPaymentAttempts(attemptDtos);

        return dto;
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
