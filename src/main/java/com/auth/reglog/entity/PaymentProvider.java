package com.auth.reglog.entity;

/**
 * Supported payment gateway providers.
 * Adding a new gateway only requires adding an enum value here
 * and creating a PaymentGateway implementation bean.
 */
public enum PaymentProvider {
    RAZORPAY("Razorpay (Cards, UPI, NetBanking)", true),
    CASHFREE("Cashfree Payments (Original Gateway)", true),
    COD("Cash on Delivery", false);

    private final String displayName;
    private final boolean online;

    PaymentProvider(String displayName, boolean online) {
        this.displayName = displayName;
        this.online = online;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isOnline() {
        return online;
    }
}
