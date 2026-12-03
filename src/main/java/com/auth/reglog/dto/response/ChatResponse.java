package com.auth.reglog.dto.response;

import java.math.BigDecimal;
import java.util.List;

public class ChatResponse {

    private String reply;
    private List<RecommendedProduct> products;
    private List<String> sources;
    private String mode;

    public static class RecommendedProduct {
        private Long id;
        private String name;
        private BigDecimal price;
        private Integer stock;
        private String categoryName;
        private String audience;
        private String occasion;
        private String imageUrl;
        private String url;

        public RecommendedProduct() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getStock() { return stock; }
        public void setStock(Integer stock) { this.stock = stock; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public String getAudience() { return audience; }
        public void setAudience(String audience) { this.audience = audience; }
        public String getOccasion() { return occasion; }
        public void setOccasion(String occasion) { this.occasion = occasion; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public List<RecommendedProduct> getProducts() { return products; }
    public void setProducts(List<RecommendedProduct> products) { this.products = products; }
    public List<String> getSources() { return sources; }
    public void setSources(List<String> sources) { this.sources = sources; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
}
