package com.auth.reglog.dto.response;

import java.math.BigDecimal;

public class OrderSummaryResponse {

    private BigDecimal subtotal;
    private BigDecimal shipping;
    private int totalProducts;
    private BigDecimal total;

    public OrderSummaryResponse() {
    }

    public OrderSummaryResponse(BigDecimal subtotal, BigDecimal shipping, int totalProducts, BigDecimal total) {
        this.subtotal = subtotal;
        this.shipping = shipping;
        this.totalProducts = totalProducts;
        this.total = total;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getShipping() {
        return shipping;
    }

    public void setShipping(BigDecimal shipping) {
        this.shipping = shipping;
    }

    public int getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(int totalProducts) {
        this.totalProducts = totalProducts;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
