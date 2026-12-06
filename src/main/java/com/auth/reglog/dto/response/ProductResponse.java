package com.auth.reglog.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO for product list/detail responses.
 */
public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private int stock;
    private String categoryName;
    private Long categoryId;
    private List<String> imageUrls;
    private String audience;
    private String occasion;
    private String originState;
    private double averageRating;
    private long reviewCount;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer notifiedSubscribersCount;

    public ProductResponse() {
    }

    public ProductResponse(Long id, String name, String description,
                           BigDecimal price, int stock,
                           String categoryName, Long categoryId,
                           List<String> imageUrls) {
        this(id, name, description, price, stock, categoryName, categoryId, imageUrls, "WOMEN", null);
    }

    public ProductResponse(Long id, String name, String description,
                           BigDecimal price, int stock,
                           String categoryName, Long categoryId,
                           List<String> imageUrls,
                           String audience, String occasion) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.categoryName = categoryName;
        this.categoryId = categoryId;
        this.imageUrls = imageUrls;
        this.audience = audience;
        this.occasion = occasion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public List<String> getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getOriginState() {
        return originState;
    }

    public void setOriginState(String originState) {
        this.originState = originState;
    }

    public Integer getNotifiedSubscribersCount() {
        return notifiedSubscribersCount;
    }

    public void setNotifiedSubscribersCount(Integer notifiedSubscribersCount) {
        this.notifiedSubscribersCount = notifiedSubscribersCount;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }

    public long getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(long reviewCount) {
        this.reviewCount = reviewCount;
    }
}
