package com.auth.reglog.dto.response;

import java.util.List;

/**
 * Response object containing logged-in username and list of products
 * as specified in the Product Service requirements.
 */
public class ProductCatalogResponse {

    private String username;
    private List<ProductResponse> products;

    public ProductCatalogResponse() {
    }

    public ProductCatalogResponse(String username, List<ProductResponse> products) {
        this.username = username;
        this.products = products;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public List<ProductResponse> getProducts() {
        return products;
    }

    public void setProducts(List<ProductResponse> products) {
        this.products = products;
    }

    // Alias for frontend compatibility expecting data
    public List<ProductResponse> getData() {
        return products;
    }
}
