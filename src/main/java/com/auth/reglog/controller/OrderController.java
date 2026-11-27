package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.payment.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getUserOrders(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        List<OrderResponse> orders = orderService.getUserOrders(user);
        return ResponseEntity.ok(ApiResponse.of("Orders retrieved successfully", orders));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<ApiResponse> getOrderByNumber(
            @PathVariable String orderNumber,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        OrderResponse order = orderService.getOrderByNumber(user, orderNumber);
        return ResponseEntity.ok(ApiResponse.of("Order details retrieved", order));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
