package com.auth.reglog.entity;

public enum OrderStatus {
    SUCCESS,
    PAYMENT_PENDING,
    PAID,
    CONFIRMED,
    PAYMENT_FAILED,
    REFUND_REQUIRED,
    REFUNDED,
    EXPIRED,
    CANCELLED
}
