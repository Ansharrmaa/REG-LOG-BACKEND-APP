package com.auth.reglog.controller;

import com.auth.reglog.dto.request.ProductReviewRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductReview;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.ProductReviewRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
@Tag(name = "Product Reviews", description = "Verified-buyer star ratings and reviews")
public class ProductReviewController {

    private static final List<OrderStatus> PAID_STATUSES = List.of(
            OrderStatus.SUCCESS, OrderStatus.PAID, OrderStatus.CONFIRMED
    );

    private final ProductRepository productRepository;
    private final ProductReviewRepository reviewRepository;
    private final OrderRepository orderRepository;

    public ProductReviewController(ProductRepository productRepository,
                                   ProductReviewRepository reviewRepository,
                                   OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping
    @Operation(summary = "List product reviews", description = "Returns rating summary and customer reviews for a product.")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse> getReviews(
            @PathVariable("productId") Long productId,
            HttpServletRequest request
    ) {
        productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        User currentUser = request.getAttribute("currentUser") instanceof User u ? u : null;
        return ResponseEntity.ok(ApiResponse.of("Reviews retrieved", buildSummary(productId, currentUser)));
    }

    @PostMapping
    @Operation(summary = "Submit or update review", description = "Submits a star rating & review. Verifies buyer purchase status from orders.")
    @Transactional
    public ResponseEntity<ApiResponse> submitReview(
            @PathVariable("productId") Long productId,
            @Valid @RequestBody ProductReviewRequest body,
            HttpServletRequest request
    ) {
        Object attr = request.getAttribute("currentUser");
        if (!(attr instanceof User currentUser)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Please sign in to submit a review");
        }

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        boolean verified = orderRepository.hasUserPurchasedProduct(currentUser, productId, PAID_STATUSES);

        ProductReview review = reviewRepository.findByProductIdAndUserId(productId, currentUser.getId())
                .orElseGet(ProductReview::new);
        review.setProduct(product);
        review.setUser(currentUser);
        review.setRating(body.getRating());
        review.setTitle(body.getTitle() != null ? body.getTitle().trim() : null);
        review.setComment(body.getComment().trim());
        review.setVerifiedPurchase(verified);
        reviewRepository.save(review);

        return ResponseEntity.ok(ApiResponse.of("Review saved successfully", buildSummary(productId, currentUser)));
    }

    private Map<String, Object> buildSummary(Long productId, User currentUser) {
        List<ProductReview> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(productId);
        double avg = reviews.stream()
                .mapToInt(ProductReview::getRating)
                .average()
                .orElse(0.0);
        long verifiedCount = reviews.stream().filter(ProductReview::isVerifiedPurchase).count();

        List<Map<String, Object>> reviewDtos = reviews.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("authorName", r.getUser().getFullName() != null && !r.getUser().getFullName().isBlank()
                    ? r.getUser().getFullName()
                    : r.getUser().getUsername());
            m.put("rating", r.getRating());
            m.put("title", r.getTitle());
            m.put("comment", r.getComment());
            m.put("verifiedPurchase", r.isVerifiedPurchase());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).toList();

        boolean currentUserPurchased = currentUser != null
                && orderRepository.hasUserPurchasedProduct(currentUser, productId, PAID_STATUSES);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("averageRating", Math.round(avg * 10.0) / 10.0);
        summary.put("reviewCount", reviews.size());
        summary.put("verifiedCount", verifiedCount);
        summary.put("currentUserPurchased", currentUserPurchased);
        summary.put("reviews", reviewDtos);
        return summary;
    }
}
