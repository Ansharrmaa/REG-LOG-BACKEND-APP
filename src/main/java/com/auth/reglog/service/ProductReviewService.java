package com.auth.reglog.service;

import com.auth.reglog.dto.request.ProductReviewRequest;
import com.auth.reglog.dto.response.ProductReviewResponse;
import com.auth.reglog.dto.response.ProductReviewsSummaryResponse;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductReview;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.ProductReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service handling product star ratings, verified-buyer badges, and patron feedback.
 */
@Service
public class ProductReviewService {

    private static final List<OrderStatus> VERIFIED_PURCHASE_STATUSES = List.of(
            OrderStatus.SUCCESS,
            OrderStatus.PAID,
            OrderStatus.CONFIRMED
    );

    private final ProductReviewRepository productReviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public ProductReviewService(
            ProductReviewRepository productReviewRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository
    ) {
        this.productReviewRepository = productReviewRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public ProductReviewsSummaryResponse getReviewsSummary(Long productId, User currentUser) {
        ensureProductExists(productId);
        return buildSummary(productId, currentUser);
    }

    @Transactional
    public ProductReviewsSummaryResponse submitReview(Long productId, User currentUser, ProductReviewRequest request) {
        if (currentUser == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Please sign in to publish a review");
        }
        Product product = ensureProductExists(productId);

        boolean verifiedPurchase = orderRepository.hasUserPurchasedProduct(
                currentUser,
                productId,
                VERIFIED_PURCHASE_STATUSES
        );

        ProductReview review = productReviewRepository
                .findByProductIdAndUserId(productId, currentUser.getId())
                .orElseGet(() -> {
                    ProductReview fresh = new ProductReview();
                    fresh.setProduct(product);
                    fresh.setUser(currentUser);
                    return fresh;
                });

        review.setRating(request.getRating());
        review.setTitle(trimToNull(request.getTitle()));
        review.setComment(request.getComment().trim());
        review.setVerifiedPurchase(verifiedPurchase || review.isVerifiedPurchase());

        productReviewRepository.saveAndFlush(review);
        return buildSummary(productId, currentUser);
    }

    @Transactional
    public ProductReviewsSummaryResponse deleteReview(Long productId, Long reviewId, User currentUser) {
        if (currentUser == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        ensureProductExists(productId);

        ProductReview review = productReviewRepository.findById(reviewId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Review not found"));

        if (!review.getProduct().getId().equals(productId)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Review does not belong to the requested product");
        }

        boolean isAuthor = review.getUser() != null && review.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isAuthor && !isAdmin) {
            throw new AuthException(HttpStatus.FORBIDDEN, "You can only delete your own review");
        }

        productReviewRepository.delete(review);
        productReviewRepository.flush();
        return buildSummary(productId, currentUser);
    }

    private Product ensureProductExists(Long productId) {
        return productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));
    }

    private ProductReviewsSummaryResponse buildSummary(Long productId, User currentUser) {
        List<ProductReview> entities = productReviewRepository.findByProductIdOrderByCreatedAtDesc(productId);

        Map<Integer, Integer> breakdown = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            breakdown.put(star, 0);
        }

        int totalRating = 0;
        int verifiedCount = 0;
        ProductReviewResponse currentUserReview = null;

        List<ProductReviewResponse> responses = new java.util.ArrayList<>(entities.size());
        for (ProductReview entity : entities) {
            int clampedStar = Math.max(1, Math.min(5, entity.getRating()));
            totalRating += clampedStar;
            breakdown.put(clampedStar, breakdown.getOrDefault(clampedStar, 0) + 1);
            if (entity.isVerifiedPurchase()) {
                verifiedCount++;
            }

            boolean isAuthor = currentUser != null && entity.getUser() != null
                    && entity.getUser().getId().equals(currentUser.getId());
            boolean canDelete = isAuthor || (currentUser != null && currentUser.getRole() == Role.ADMIN);

            ProductReviewResponse dto = new ProductReviewResponse(
                    entity.getId(),
                    resolveDisplayName(entity.getUser()),
                    clampedStar,
                    entity.getTitle(),
                    entity.getComment(),
                    entity.isVerifiedPurchase(),
                    entity.getCreatedAt(),
                    canDelete
            );
            responses.add(dto);
            if (isAuthor) {
                currentUserReview = dto;
            }
        }

        int reviewCount = responses.size();
        double averageRating = reviewCount == 0
                ? 0.0
                : Math.round((totalRating * 10.0) / reviewCount) / 10.0;

        boolean currentUserPurchased = currentUser != null && orderRepository.hasUserPurchasedProduct(
                currentUser,
                productId,
                VERIFIED_PURCHASE_STATUSES
        );

        return new ProductReviewsSummaryResponse(
                averageRating,
                reviewCount,
                verifiedCount,
                currentUserPurchased,
                currentUserReview,
                breakdown,
                responses
        );
    }

    private String resolveDisplayName(User user) {
        if (user == null) {
            return "Siya Vastra Patron";
        }
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName().trim();
        }
        return user.getUsername();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
