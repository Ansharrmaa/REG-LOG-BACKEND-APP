package com.auth.reglog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

@Configuration
@ConfigurationProperties(prefix = "app.payments")
public class PaymentProperties {

    private int orderExpiryMinutes = 30;
    private int maxRetries = 5;
    private RazorpayProps razorpay = new RazorpayProps();
    private CashfreeProps cashfree = new CashfreeProps();
    private CodProps cod = new CodProps();

    @Bean(name = "paymentRestTemplate")
    public RestTemplate paymentRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(15000);
        return new RestTemplate(factory);
    }

    public static class RazorpayProps {
        private boolean enabled = true;
        private boolean testSimulation = true;
        private String testSecret = "siyavastra_rzp_test_hmac_secret";
        private String keyId = "";
        private String keySecret = "";
        private String webhookSecret = "";
        private String baseUrl = "https://api.razorpay.com/v1";

        public boolean isLiveKeyConfigured() {
            return keyId != null && !keyId.isBlank() && !keyId.contains("CHANGE_ME")
                && keySecret != null && !keySecret.isBlank() && !keySecret.contains("CHANGE_ME");
        }

        public boolean isConfigured() {
            return isLiveKeyConfigured() || testSimulation;
        }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public boolean isTestSimulation() { return testSimulation; }
        public void setTestSimulation(boolean testSimulation) { this.testSimulation = testSimulation; }
        public String getTestSecret() { return testSecret; }
        public void setTestSecret(String testSecret) { this.testSecret = testSecret; }
        public String getKeyId() { return keyId; }
        public void setKeyId(String keyId) { this.keyId = keyId; }
        public String getKeySecret() { return keySecret; }
        public void setKeySecret(String keySecret) { this.keySecret = keySecret; }
        public String getWebhookSecret() { return webhookSecret; }
        public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    }

    public static class CashfreeProps {
        private boolean enabled = true;
        private String appId = "";
        private String secretKey = "";
        private String apiVersion = "2023-08-01";
        private String baseUrl = "https://api.cashfree.com/pg";
        private String mode = "production";

        public boolean isConfigured() {
            return appId != null && !appId.isBlank() && !appId.contains("CHANGE_ME")
                && secretKey != null && !secretKey.isBlank() && !secretKey.contains("CHANGE_ME");
        }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAppId() { return appId; }
        public void setAppId(String appId) { this.appId = appId; }
        public String getSecretKey() { return secretKey; }
        public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
        public String getApiVersion() { return apiVersion; }
        public void setApiVersion(String apiVersion) { this.apiVersion = apiVersion; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
    }

    public static class CodProps {
        private boolean enabled = true;
        private BigDecimal maxAmount = new BigDecimal("100000");

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public BigDecimal getMaxAmount() { return maxAmount; }
        public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }
    }

    public int getOrderExpiryMinutes() { return orderExpiryMinutes; }
    public void setOrderExpiryMinutes(int orderExpiryMinutes) { this.orderExpiryMinutes = orderExpiryMinutes; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public RazorpayProps getRazorpay() { return razorpay; }
    public void setRazorpay(RazorpayProps razorpay) { this.razorpay = razorpay; }
    public CashfreeProps getCashfree() { return cashfree; }
    public void setCashfree(CashfreeProps cashfree) { this.cashfree = cashfree; }
    public CodProps getCod() { return cod; }
    public void setCod(CodProps cod) { this.cod = cod; }
}
