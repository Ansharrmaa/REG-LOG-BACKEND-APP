package com.auth.reglog.service;

import com.auth.reglog.entity.CartItem;
import com.auth.reglog.entity.Coupon;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.CouponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Server-authoritative promo coupon validation and discount calculation.
 */
@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final CartItemRepository cartItemRepository;

    public CouponService(CouponRepository couponRepository, CartItemRepository cartItemRepository) {
        this.couponRepository = couponRepository;
        this.cartItemRepository = cartItemRepository;
    }

    public record CouponEvaluation(
            String code,
            String description,
            String discountType,
            BigDecimal discountValue,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal shippingFee,
            BigDecimal finalTotal
    ) {}

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listActiveCoupons() {
        Instant now = Instant.now();
        return couponRepository.findByActiveTrueOrderByIdAsc().stream()
                .filter(c -> c.getExpiresAt() == null || c.getExpiresAt().isAfter(now))
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("code", c.getCode());
                    m.put("description", c.getDescription());
                    m.put("discountType", c.getDiscountType().name());
                    m.put("discountValue", c.getDiscountValue());
                    m.put("minOrderAmount", c.getMinOrderAmount());
                    m.put("maxDiscountAmount", c.getMaxDiscountAmount());
                    return m;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public CouponEvaluation validateForUserCart(User user, String rawCode) {
        List<CartItem> items = cartItemRepository.findByUserOrderByCreatedAtDesc(user);
        if (items.isEmpty()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Add items to your bag before applying a promo code.");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : items) {
            subtotal = subtotal.add(
                    item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
            );
        }

        return evaluateCoupon(rawCode, subtotal);
    }

    @Transactional(readOnly = true)
    public CouponEvaluation evaluateCoupon(String rawCode, BigDecimal subtotal) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Please enter a promo code.");
        }
        String normalizedCode = rawCode.trim().toUpperCase(Locale.ROOT);
        Coupon coupon = couponRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST,
                        "Invalid promo code '" + normalizedCode + "'. Try PRIVE1500, FESTIVE15, or SILK10."));

        if (!coupon.isActive()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Promo code '" + coupon.getCode() + "' is no longer active.");
        }

        if (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Promo code '" + coupon.getCode() + "' has expired.");
        }

        BigDecimal safeSubtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
        if (safeSubtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST,
                    String.format("Code %s requires a minimum bag subtotal of ₹%,.0f.",
                            coupon.getCode(), coupon.getMinOrderAmount()));
        }

        BigDecimal discount;
        if (coupon.getDiscountType() == Coupon.DiscountType.FLAT) {
            discount = coupon.getDiscountValue();
        } else {
            discount = safeSubtotal
                    .multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        }

        if (discount.compareTo(safeSubtotal) > 0) {
            discount = safeSubtotal;
        }
        discount = discount.setScale(2, RoundingMode.HALF_UP);

        BigDecimal shippingFee = CartService.calculateShipping(safeSubtotal);
        BigDecimal finalTotal = safeSubtotal.subtract(discount).max(BigDecimal.ZERO).add(shippingFee);

        return new CouponEvaluation(
                coupon.getCode(),
                coupon.getDescription(),
                coupon.getDiscountType().name(),
                coupon.getDiscountValue(),
                safeSubtotal,
                discount,
                shippingFee,
                finalTotal
        );
    }
}
