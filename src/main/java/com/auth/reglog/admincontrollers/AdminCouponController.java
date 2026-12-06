package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminAuditLogService;
import com.auth.reglog.dto.request.AdminCouponRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin/coupons")
public class AdminCouponController {

    private final CouponService couponService;
    private final AdminAuditLogService auditLogService;

    public AdminCouponController(CouponService couponService, AdminAuditLogService auditLogService) {
        this.couponService = couponService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> listCoupons() {
        return ResponseEntity.ok(ApiResponse.of("Coupons retrieved", couponService.listAllCouponsForAdmin()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createCoupon(@Valid @RequestBody AdminCouponRequest request) {
        Map<String, Object> created = couponService.createCoupon(request);
        auditLogService.record(
                "CREATE_COUPON",
                "COUPON",
                String.valueOf(created.get("code")),
                "Created " + created.get("discountType") + " promo " + created.get("code")
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Coupon created successfully", created));
    }

    @PutMapping("/{id}/toggle")
    public ResponseEntity<ApiResponse> toggleCoupon(@PathVariable("id") Long id) {
        Map<String, Object> updated = couponService.toggleCouponActive(id);
        auditLogService.record(
                "TOGGLE_COUPON",
                "COUPON",
                String.valueOf(updated.get("code")),
                "Set coupon " + updated.get("code") + " active=" + updated.get("active")
        );
        return ResponseEntity.ok(ApiResponse.of("Coupon status updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteCoupon(@PathVariable("id") Long id) {
        couponService.deleteCoupon(id);
        auditLogService.record("DELETE_COUPON", "COUPON", String.valueOf(id), "Deleted coupon #" + id);
        return ResponseEntity.ok(ApiResponse.of("Coupon deleted successfully"));
    }
}
