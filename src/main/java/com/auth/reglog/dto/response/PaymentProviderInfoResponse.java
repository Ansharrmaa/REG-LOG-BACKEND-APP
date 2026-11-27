package com.auth.reglog.dto.response;

import com.auth.reglog.entity.PaymentProvider;

public class PaymentProviderInfoResponse {

    private PaymentProvider provider;
    private String displayName;
    private boolean online;
    private boolean enabled;
    private boolean configured;
    private String description;
    private String badge;

    public PaymentProviderInfoResponse() {}

    public PaymentProviderInfoResponse(PaymentProvider provider, String displayName, boolean online,
                                       boolean enabled, boolean configured, String description, String badge) {
        this.provider = provider;
        this.displayName = displayName;
        this.online = online;
        this.enabled = enabled;
        this.configured = configured;
        this.description = description;
        this.badge = badge;
    }

    public PaymentProvider getProvider() { return provider; }
    public void setProvider(PaymentProvider provider) { this.provider = provider; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isConfigured() { return configured; }
    public void setConfigured(boolean configured) { this.configured = configured; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
}
