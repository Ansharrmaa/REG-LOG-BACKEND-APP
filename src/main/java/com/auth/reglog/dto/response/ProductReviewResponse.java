package com.auth.reglog.dto.response;

import java.time.Instant;

/**
 * Single customer review entry returned for product detail displays.
 */
public class ProductReviewResponse {

    private Long id;
    private String authorName;
    private int rating;
    private String title;
    private String comment;
    private boolean verifiedPurchase;
    private Instant createdAt;
    private boolean canDelete;

    public ProductReviewResponse() {
    }

    public ProductReviewResponse(
            Long id,
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            Instant createdAt,
            boolean canDelete
    ) {
        this.id = id;
        this.authorName = authorName;
        this.rating = rating;
        this.title = title;
        this.comment = comment;
        this.verifiedPurchase = verifiedPurchase;
        this.createdAt = createdAt;
        this.canDelete = canDelete;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public boolean isVerifiedPurchase() {
        return verifiedPurchase;
    }

    public void setVerifiedPurchase(boolean verifiedPurchase) {
        this.verifiedPurchase = verifiedPurchase;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isCanDelete() {
        return canDelete;
    }

    public void setCanDelete(boolean canDelete) {
        this.canDelete = canDelete;
    }
}
