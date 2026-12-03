package com.auth.reglog.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Aggregated reviews payload matching storefront review summary contracts.
 */
public class ProductReviewsSummaryResponse {

    private double averageRating;
    private int reviewCount;
    private int verifiedCount;
    private boolean currentUserPurchased;
    private ProductReviewResponse currentUserReview;
    private Map<Integer, Integer> ratingBreakdown;
    private List<ProductReviewResponse> reviews;

    public ProductReviewsSummaryResponse() {
    }

    public ProductReviewsSummaryResponse(
            double averageRating,
            int reviewCount,
            int verifiedCount,
            boolean currentUserPurchased,
            ProductReviewResponse currentUserReview,
            Map<Integer, Integer> ratingBreakdown,
            List<ProductReviewResponse> reviews
    ) {
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
        this.verifiedCount = verifiedCount;
        this.currentUserPurchased = currentUserPurchased;
        this.currentUserReview = currentUserReview;
        this.ratingBreakdown = ratingBreakdown;
        this.reviews = reviews;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public int getVerifiedCount() {
        return verifiedCount;
    }

    public void setVerifiedCount(int verifiedCount) {
        this.verifiedCount = verifiedCount;
    }

    public boolean isCurrentUserPurchased() {
        return currentUserPurchased;
    }

    public void setCurrentUserPurchased(boolean currentUserPurchased) {
        this.currentUserPurchased = currentUserPurchased;
    }

    public ProductReviewResponse getCurrentUserReview() {
        return currentUserReview;
    }

    public void setCurrentUserReview(ProductReviewResponse currentUserReview) {
        this.currentUserReview = currentUserReview;
    }

    public Map<Integer, Integer> getRatingBreakdown() {
        return ratingBreakdown;
    }

    public void setRatingBreakdown(Map<Integer, Integer> ratingBreakdown) {
        this.ratingBreakdown = ratingBreakdown;
    }

    public List<ProductReviewResponse> getReviews() {
        return reviews;
    }

    public void setReviews(List<ProductReviewResponse> reviews) {
        this.reviews = reviews;
    }
}
