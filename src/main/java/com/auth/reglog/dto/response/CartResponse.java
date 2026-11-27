package com.auth.reglog.dto.response;

import java.util.List;

public class CartResponse {

    private List<CartItemResponse> items;
    private OrderSummaryResponse summary;

    public CartResponse() {
    }

    public CartResponse(List<CartItemResponse> items, OrderSummaryResponse summary) {
        this.items = items;
        this.summary = summary;
    }

    public List<CartItemResponse> getItems() {
        return items;
    }

    public void setItems(List<CartItemResponse> items) {
        this.items = items;
    }

    public OrderSummaryResponse getSummary() {
        return summary;
    }

    public void setSummary(OrderSummaryResponse summary) {
        this.summary = summary;
    }
}
