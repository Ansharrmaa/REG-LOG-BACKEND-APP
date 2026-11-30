package com.auth.reglog.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AddToCartRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    private Integer quantity = 1;

    @Size(max = 500, message = "Customization note cannot exceed 500 characters")
    private String customizationNote;

    public AddToCartRequest() {
    }

    public AddToCartRequest(Long productId) {
        this.productId = productId;
        this.quantity = 1;
    }

    public AddToCartRequest(Long productId, Integer quantity) {
        this.productId = productId;
        this.quantity = quantity != null && quantity > 0 ? quantity : 1;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity != null && quantity > 0 ? quantity : 1;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getCustomizationNote() {
        return customizationNote;
    }

    public void setCustomizationNote(String customizationNote) {
        this.customizationNote = customizationNote;
    }
}
