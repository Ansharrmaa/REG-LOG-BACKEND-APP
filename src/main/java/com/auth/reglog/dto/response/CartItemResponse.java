package com.auth.reglog.dto.response;

import java.math.BigDecimal;

public class CartItemResponse {

    private Long productId;
    private String name;
    private String firstImageUrl;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal itemTotal;
    private int stock;
    private String customizationNote;

    public CartItemResponse() {
    }

    public CartItemResponse(Long productId, String name, String firstImageUrl,
                            BigDecimal unitPrice, int quantity, BigDecimal itemTotal, int stock) {
        this(productId, name, firstImageUrl, unitPrice, quantity, itemTotal, stock, null);
    }

    public CartItemResponse(Long productId, String name, String firstImageUrl,
                            BigDecimal unitPrice, int quantity, BigDecimal itemTotal, int stock,
                            String customizationNote) {
        this.productId = productId;
        this.name = name;
        this.firstImageUrl = firstImageUrl;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.itemTotal = itemTotal;
        this.stock = stock;
        this.customizationNote = customizationNote;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFirstImageUrl() {
        return firstImageUrl;
    }

    public void setFirstImageUrl(String firstImageUrl) {
        this.firstImageUrl = firstImageUrl;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getItemTotal() {
        return itemTotal;
    }

    public void setItemTotal(BigDecimal itemTotal) {
        this.itemTotal = itemTotal;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getCustomizationNote() {
        return customizationNote;
    }

    public void setCustomizationNote(String customizationNote) {
        this.customizationNote = customizationNote;
    }
}
