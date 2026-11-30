package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
@Tag(name = "Coupons", description = "Privé promo code listing and server-side validation")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping("/available")
    @Operation(summary = "List active promo codes", description = "Lists currently active Privé and festive coupons.")
    public ResponseEntity<ApiResponse> getAvailableCoupons(HttpServletRequest request) {
        getAuthenticatedUser(request);
        return ResponseEntity.ok(ApiResponse.of("Available coupons fetched", couponService.listActiveCoupons()));
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate coupon against cart", description = "Validates a promo code strictly against live DB cart totals.")
    public ResponseEntity<ApiResponse> validateCoupon(
            @RequestBody Map<String, String> payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        String code = payload != null ? payload.get("code") : null;
        CouponService.CouponEvaluation result = couponService.validateForUserCart(user, code);
        return ResponseEntity.ok(ApiResponse.of("Promo code '" + result.code() + "' applied", result));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
