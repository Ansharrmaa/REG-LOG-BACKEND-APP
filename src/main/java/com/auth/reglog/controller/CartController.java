package com.auth.reglog.controller;

import com.auth.reglog.dto.request.AddToCartRequest;
import com.auth.reglog.dto.request.UpdateCartRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.CartCountResponse;
import com.auth.reglog.dto.response.CartResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Cart operations.
 * Requires logged-in user; user is always resolved from AuthenticationFilter.
 */
@RestController
@RequestMapping("/api/cart")
@Tag(name = "Cart", description = "Shopping cart operations")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    /**
     * POST /api/cart/add
     * Adds a product to the user's cart (or increments quantity).
     */
    @PostMapping("/add")
    @Operation(summary = "Add product to cart", description = "Adds a product or increments quantity by 1. Requires login.")
    public ResponseEntity<ApiResponse> addToCart(
            @Valid @RequestBody(required = false) AddToCartRequest requestBody,
            @RequestParam(value = "productId", required = false) Long queryProductId,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        Long productId = requestBody != null ? requestBody.getProductId() : queryProductId;
        int quantity = requestBody != null && requestBody.getQuantity() != null ? requestBody.getQuantity() : 1;
        String customizationNote = requestBody != null ? requestBody.getCustomizationNote() : null;

        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID is required");
        }

        CartResponse cart = cartService.addToCart(user, productId, quantity, customizationNote);
        return ResponseEntity.ok(ApiResponse.of("Product added to cart successfully", cart));
    }

    /**
     * GET /api/cart
     * Returns all items in the logged-in user's cart and the calculated order summary.
     */
    @GetMapping
    @Operation(summary = "Get user cart", description = "Returns cart items and calculated order summary. Requires login.")
    public ResponseEntity<ApiResponse> getCart(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        CartResponse cart = cartService.getCart(user);
        return ResponseEntity.ok(ApiResponse.of("Cart retrieved successfully", cart));
    }

    /**
     * PUT /api/cart/update
     * Updates the quantity of a product in the user's cart. A quantity of 0 removes it.
     */
    @PutMapping("/update")
    @Operation(summary = "Update cart item quantity", description = "Updates quantity. 0 removes the item. Requires login.")
    public ResponseEntity<ApiResponse> updateCart(
            @Valid @RequestBody UpdateCartRequest requestBody,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        CartResponse cart = cartService.updateCartItem(user, requestBody.getProductId(), requestBody.getQuantity());
        return ResponseEntity.ok(ApiResponse.of("Cart updated successfully", cart));
    }

    /**
     * DELETE /api/cart/remove
     * Removes a product from the user's cart.
     */
    @DeleteMapping("/remove")
    @Operation(summary = "Remove item from cart", description = "Removes product from cart. Requires login.")
    public ResponseEntity<ApiResponse> removeFromCart(
            @RequestParam(value = "productId", required = false) Long queryProductId,
            @RequestBody(required = false) AddToCartRequest body,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        Long productId = queryProductId != null ? queryProductId : (body != null ? body.getProductId() : null);

        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID is required");
        }

        CartResponse cart = cartService.removeFromCart(user, productId);
        return ResponseEntity.ok(ApiResponse.of("Item removed from cart successfully", cart));
    }

    /**
     * GET /api/cart/count
     * Returns the total count (sum of quantities) of items in the user's cart.
     */
    @GetMapping("/count")
    @Operation(summary = "Get total cart quantity", description = "Returns total item count in cart. Requires login.")
    public ResponseEntity<CartCountResponse> getCartCount(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        CartCountResponse response = cartService.getCartCount(user);
        return ResponseEntity.ok(response);
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        Object userObj = request.getAttribute("currentUser");
        if (userObj instanceof User user) {
            if (user.getRole() == com.auth.reglog.entity.Role.ADMIN) {
                throw new AuthException(
                        HttpStatus.FORBIDDEN,
                        "Administrator accounts cannot use the shopping bag or place customer orders. Return to the Admin Dashboard."
                );
            }
            return user;
        }
        throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required to access cart");
    }
}
