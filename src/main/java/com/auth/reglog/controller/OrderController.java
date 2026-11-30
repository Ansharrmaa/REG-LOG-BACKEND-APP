package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.OrdersListResponse;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.payment.GstInvoicePdfGenerator;
import com.auth.reglog.service.payment.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final GstInvoicePdfGenerator invoicePdfGenerator;

    public OrderController(OrderService orderService, GstInvoicePdfGenerator invoicePdfGenerator) {
        this.orderService = orderService;
        this.invoicePdfGenerator = invoicePdfGenerator;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getUserOrders(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        OrdersListResponse response = orderService.getSuccessfulOrdersForUser(user);
        return ResponseEntity.ok(ApiResponse.of("Orders retrieved successfully", response));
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

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<ApiResponse> cancelOrder(
            @PathVariable String orderNumber,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        OrderResponse cancelled = orderService.cancelOrder(user, orderNumber);
        return ResponseEntity.ok(ApiResponse.of("Order #" + orderNumber + " cancelled successfully", cancelled));
    }

    @GetMapping("/{orderNumber}/invoice")
    public ResponseEntity<byte[]> downloadInvoice(
            @PathVariable String orderNumber,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        Order order = orderService.getOrderForInvoice(user, orderNumber);
        byte[] pdfBytes = invoicePdfGenerator.generateInvoice(order);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("SiyaVastra-Invoice-" + order.getOrderNumber() + ".pdf")
                        .build()
        );
        headers.setContentLength(pdfBytes.length);
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
