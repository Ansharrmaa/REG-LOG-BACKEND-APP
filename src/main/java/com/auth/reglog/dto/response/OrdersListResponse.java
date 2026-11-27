package com.auth.reglog.dto.response;

import java.util.List;

public class OrdersListResponse {

    private String username;
    private List<OrderResponse> orders;

    public OrdersListResponse() {}

    public OrdersListResponse(String username, List<OrderResponse> orders) {
        this.username = username;
        this.orders = orders;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public List<OrderResponse> getOrders() { return orders; }
    public void setOrders(List<OrderResponse> orders) { this.orders = orders; }
}
