package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminAuditLogService;
import com.auth.reglog.adminservices.AdminService;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.entity.FulfillmentStatus;
import com.auth.reglog.service.payment.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * REST controller for administrative management.
 * All /admin/** routes require the ADMIN role (enforced by AuthenticationFilter).
 */
@RestController
@RequestMapping("/admin")
@Tag(name = "Admin", description = "Administrative operations restricted to ADMIN role")
public class AdminController {

    private final AdminService adminService;
    private final OrderService orderService;
    private AdminAuditLogService auditLogService;

    public AdminController(AdminService adminService, OrderService orderService) {
        this.adminService = adminService;
        this.orderService = orderService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAuditLogService(AdminAuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Admin dashboard stats", description = "Returns system stats. Requires ADMIN role.")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> stats = adminService.getDashboardStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/orders")
    @Operation(summary = "List recent customer orders", description = "Returns recent confirmed, packed, shipped, delivered, or cancelled orders for fulfillment management.")
    public ResponseEntity<ApiResponse> listRecentOrders() {
        List<OrderResponse> orders = orderService.getRecentOrdersForAdmin();
        return ResponseEntity.ok(ApiResponse.of("Orders retrieved successfully", orders));
    }

    @PutMapping("/orders/{orderNumber}/fulfillment")
    @Operation(summary = "Update order fulfillment stage", description = "Advances an order through CONFIRMED -> PACKED -> SHIPPED -> DELIVERED and emails the customer.")
    public ResponseEntity<ApiResponse> updateOrderFulfillment(
            @PathVariable("orderNumber") String orderNumber,
            @RequestBody Map<String, String> body
    ) {
        String raw = body != null ? body.get("status") : null;
        if (raw == null || raw.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.of("Fulfillment status is required"));
        }
        FulfillmentStatus target = FulfillmentStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        OrderResponse updated = orderService.updateFulfillmentStatus(orderNumber, target);
        if (auditLogService != null) {
            auditLogService.record("UPDATE_FULFILLMENT", "ORDER", orderNumber, "Set fulfillment=" + target.name());
        }
        return ResponseEntity.ok(ApiResponse.of("Order updated to " + target.name(), updated));
    }

    @PutMapping("/orders/{orderNumber}/tracking")
    @Operation(summary = "Attach courier & AWB tracking to an order")
    public ResponseEntity<ApiResponse> updateOrderTracking(
            @PathVariable("orderNumber") String orderNumber,
            @RequestBody Map<String, String> body
    ) {
        String courierName = body != null ? body.get("courierName") : null;
        String trackingNumber = body != null ? body.get("trackingNumber") : null;
        OrderResponse updated = orderService.updateOrderTracking(orderNumber, courierName, trackingNumber);
        if (auditLogService != null) {
            auditLogService.record("UPDATE_TRACKING", "ORDER", orderNumber,
                    "Courier=" + courierName + ", AWB=" + trackingNumber);
        }
        return ResponseEntity.ok(ApiResponse.of("Tracking details updated", updated));
    }

    @PutMapping("/orders/{orderNumber}/refund")
    @Operation(summary = "Process return or refund status for an order")
    public ResponseEntity<ApiResponse> processOrderRefund(
            @PathVariable("orderNumber") String orderNumber,
            @RequestBody Map<String, String> body
    ) {
        String refundStatus = body != null ? body.get("refundStatus") : null;
        String refundReason = body != null ? body.get("refundReason") : null;
        OrderResponse updated = orderService.processOrderRefund(orderNumber, refundStatus, refundReason);
        if (auditLogService != null) {
            auditLogService.record("PROCESS_REFUND", "ORDER", orderNumber,
                    "Refund=" + refundStatus + (refundReason != null ? " (" + refundReason + ")" : ""));
        }
        return ResponseEntity.ok(ApiResponse.of("Refund status updated", updated));
    }
}
