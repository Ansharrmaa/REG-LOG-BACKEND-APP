package com.auth.reglog.dto.request;

import com.auth.reglog.entity.PaymentProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class InitiatePaymentRequest {

    @NotNull(message = "Payment provider is required")
    private PaymentProvider provider;

    @NotBlank(message = "Idempotency key is required")
    private String idempotencyKey;

    @Valid
    @NotNull(message = "Shipping address is required")
    private ShippingAddressRequest shippingAddress;

    /** Optional frontend return URL for redirect/modal flows like Cashfree. */
    private String returnUrl;

    /** Optional Privé / festive promo coupon code (validated & computed strictly on backend). */
    private String couponCode;

    public PaymentProvider getProvider() { return provider; }
    public void setProvider(PaymentProvider provider) { this.provider = provider; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public ShippingAddressRequest getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(ShippingAddressRequest shippingAddress) { this.shippingAddress = shippingAddress; }
    public String getReturnUrl() { return returnUrl; }
    public void setReturnUrl(String returnUrl) { this.returnUrl = returnUrl; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
}
