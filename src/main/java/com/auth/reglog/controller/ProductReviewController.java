package com.auth.reglog.controller;

import com.auth.reglog.dto.request.ProductReviewRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.ProductReviewsSummaryResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.UserRepository;
import com.auth.reglog.service.ProductReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
@Tag(name = "Product Reviews", description = "Verified-buyer star ratings and reviews")
public class ProductReviewController {

    private final ProductReviewService productReviewService;
    private final UserRepository userRepository;

    public ProductReviewController(ProductReviewService productReviewService,
                                   UserRepository userRepository) {
        this.productReviewService = productReviewService;
        this.userRepository = userRepository;
    }

    @GetMapping
    @Operation(
        summary = "List product reviews",
        description = "Returns average rating, 5-star breakdown, verified buyer counts, and customer reviews."
    )
    public ResponseEntity<ApiResponse> getReviews(
            @PathVariable("productId") Long productId,
            HttpServletRequest request
    ) {
        User currentUser = resolveOptionalUser(request);
        ProductReviewsSummaryResponse summary = productReviewService.getReviewsSummary(productId, currentUser);
        return ResponseEntity.ok(ApiResponse.of("Reviews retrieved", summary));
    }

    @PostMapping
    @Operation(
        summary = "Submit or update review",
        description = "Submits a star rating & review. Verifies buyer purchase status from orders."
    )
    public ResponseEntity<ApiResponse> submitReview(
            @PathVariable("productId") Long productId,
            @Valid @RequestBody ProductReviewRequest body,
            HttpServletRequest request
    ) {
        User currentUser = resolveOptionalUser(request);
        if (currentUser == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Please sign in to submit a review");
        }
        ProductReviewsSummaryResponse summary = productReviewService.submitReview(productId, currentUser, body);
        return ResponseEntity.ok(ApiResponse.of("Review saved successfully", summary));
    }

    @DeleteMapping("/{reviewId}")
    @Operation(
        summary = "Delete a product review",
        description = "Allows the review author or admin to remove a review."
    )
    public ResponseEntity<ApiResponse> deleteReview(
            @PathVariable("productId") Long productId,
            @PathVariable("reviewId") Long reviewId,
            HttpServletRequest request
    ) {
        User currentUser = resolveOptionalUser(request);
        if (currentUser == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        ProductReviewsSummaryResponse summary = productReviewService.deleteReview(productId, reviewId, currentUser);
        return ResponseEntity.ok(ApiResponse.of("Review deleted successfully", summary));
    }

    private User resolveOptionalUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            return userRepository.findByUsername(auth.getName()).orElse(null);
        }
        return null;
    }
}
