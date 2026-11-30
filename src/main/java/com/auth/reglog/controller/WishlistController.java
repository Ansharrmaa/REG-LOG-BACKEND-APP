package com.auth.reglog.controller;

import com.auth.reglog.dto.request.AddToCartRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for persisted user wishlists.
 * Requires authenticated user via AuthenticationFilter.
 */
@RestController
@RequestMapping("/api/wishlist")
@Tag(name = "Wishlist", description = "Persisted user wishlist operations")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    @Operation(summary = "Get saved wishlist", description = "Returns all persisted wishlist products for the logged-in user.")
    public ResponseEntity<ApiResponse> getWishlist(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        Map<String, Object> payload = wishlistService.getWishlist(user);
        return ResponseEntity.ok(ApiResponse.of("Wishlist retrieved successfully", payload));
    }

    @PostMapping("/toggle")
    @Operation(summary = "Toggle wishlist item", description = "Adds or removes a product in the user's wishlist.")
    public ResponseEntity<ApiResponse> toggleWishlist(
            @RequestBody(required = false) AddToCartRequest body,
            @RequestParam(value = "productId", required = false) Long queryProductId,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        Long productId = body != null && body.getProductId() != null ? body.getProductId() : queryProductId;
        Map<String, Object> payload = wishlistService.toggleWishlist(user, productId);
        boolean favorited = Boolean.TRUE.equals(payload.get("favorited"));
        String msg = favorited ? "Added to your saved wishlist" : "Removed from your saved wishlist";
        return ResponseEntity.ok(ApiResponse.of(msg, payload));
    }

    @DeleteMapping("/remove")
    @Operation(summary = "Remove item from wishlist", description = "Removes a product from the user's wishlist.")
    public ResponseEntity<ApiResponse> removeFromWishlist(
            @RequestParam("productId") Long productId,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        Map<String, Object> payload = wishlistService.removeFromWishlist(user, productId);
        return ResponseEntity.ok(ApiResponse.of("Removed from wishlist", payload));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object attr = request.getAttribute("currentUser");
        if (attr instanceof User user) {
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}
