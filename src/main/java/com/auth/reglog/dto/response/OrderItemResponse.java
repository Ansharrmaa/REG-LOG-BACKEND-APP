package com.auth.reglog.dto.response;

import java.math.BigDecimal;

public class OrderItemResponse {

    private Long productId;
    private String productName;
    private String description;
    private String firstImageUrl;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineTotal;
    private BigDecimal itemTotal;
    private String customizationNote;

    public OrderItemResponse() {}

    public OrderItemResponse(Long productId, String productName, String description, String firstImageUrl,
                             BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
        this(productId, productName, description, firstImageUrl, unitPrice, quantity, lineTotal, null);
    }

    public OrderItemResponse(Long productId, String productName, String description, String firstImageUrl,
                             BigDecimal unitPrice, int quantity, BigDecimal lineTotal, String customizationNote) {
        this.productId = productId;
        this.productName = productName;
        this.description = description;
        this.firstImageUrl = firstImageUrl;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
        this.itemTotal = lineTotal;
        this.customizationNote = customizationNote;
    }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getFirstImageUrl() { return firstImageUrl; }
    public void setFirstImageUrl(String firstImageUrl) { this.firstImageUrl = firstImageUrl; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public BigDecimal getItemTotal() { return itemTotal; }
    public void setItemTotal(BigDecimal itemTotal) { this.itemTotal = itemTotal; }
    public String getCustomizationNote() { return customizationNote; }
    public void setCustomizationNote(String customizationNote) { this.customizationNote = customizationNote; }
}
