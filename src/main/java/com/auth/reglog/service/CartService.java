package com.auth.reglog.service;

import com.auth.reglog.dto.response.CartCountResponse;
import com.auth.reglog.dto.response.CartItemResponse;
import com.auth.reglog.dto.response.CartResponse;
import com.auth.reglog.dto.response.OrderSummaryResponse;
import com.auth.reglog.entity.CartItem;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service managing user shopping cart operations.
 * All prices and totals are calculated on the backend using database values.
 */
@Service
public class CartService {

    public static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("5000.00");
    public static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("250.00");

    public static BigDecimal calculateShipping(BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? BigDecimal.ZERO : STANDARD_SHIPPING_FEE;
    }

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartService(CartItemRepository cartItemRepository,
                       ProductRepository productRepository) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    /**
     * Add product to cart.
     * If already exists for this user, increments quantity by 1.
     * Otherwise creates new cart item with quantity 1.
     * Rejects if product not found or requested quantity exceeds available stock.
     */
    @Transactional
    public CartResponse addToCart(User user, Long productId) {
        return addToCart(user, productId, 1);
    }

    /**
     * Add product to cart with explicit quantity (defaults to 1 when <= 0).
     * If already exists for this user, increments quantity by requested amount.
     * Rejects if product not found or requested quantity exceeds available stock.
     */
    @Transactional
    public CartResponse addToCart(User user, Long productId, int quantityToAdd) {
        return addToCart(user, productId, quantityToAdd, null);
    }

    /**
     * Add product to cart with explicit quantity and optional blouse stitching/tailoring note.
     */
    @Transactional
    public CartResponse addToCart(User user, Long productId, int quantityToAdd, String customizationNote) {
        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID must be provided");
        }
        int increment = quantityToAdd > 0 ? quantityToAdd : 1;
        String normalizedNote = customizationNote != null && !customizationNote.isBlank()
                ? customizationNote.trim().substring(0, Math.min(500, customizationNote.trim().length()))
                : null;

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Product not found with ID: " + productId));

        if (product.getStock() <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product is currently out of stock");
        }

        Optional<CartItem> existingItemOpt = cartItemRepository.findByUserAndProduct(user, product);

        if (existingItemOpt.isPresent()) {
            CartItem item = existingItemOpt.get();
            int newQuantity = item.getQuantity() + increment;
            if (newQuantity > product.getStock()) {
                throw new AuthException(HttpStatus.BAD_REQUEST,
                        "Cannot add more. Requested quantity (" + newQuantity + ") exceeds available stock (" + product.getStock() + ")");
            }
            item.setQuantity(newQuantity);
            if (normalizedNote != null) {
                item.setCustomizationNote(normalizedNote);
            }
            cartItemRepository.save(item);
        } else {
            if (increment > product.getStock()) {
                throw new AuthException(HttpStatus.BAD_REQUEST,
                        "Cannot add more. Requested quantity (" + increment + ") exceeds available stock (" + product.getStock() + ")");
            }
            CartItem newItem = new CartItem(user, product, increment);
            newItem.setCustomizationNote(normalizedNote);
            cartItemRepository.save(newItem);
        }

        return getCart(user);
    }

    /**
     * Retrieves the logged-in user's cart items and calculates the order summary.
     */
    @Transactional(readOnly = true)
    public CartResponse getCart(User user) {
        List<CartItem> items = cartItemRepository.findByUserOrderByCreatedAtDesc(user);

        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalProducts = 0;

        for (CartItem item : items) {
            Product product = item.getProduct();
            BigDecimal unitPrice = product.getPrice();
            int quantity = item.getQuantity();
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

            subtotal = subtotal.add(itemTotal);
            totalProducts += quantity;

            String firstImageUrl = product.getImages() != null && !product.getImages().isEmpty()
                    ? product.getImages().get(0).getImageUrl()
                    : "https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=800&q=80";

            itemResponses.add(new CartItemResponse(
                    product.getId(),
                    product.getName(),
                    firstImageUrl,
                    unitPrice,
                    quantity,
                    itemTotal,
                    product.getStock(),
                    item.getCustomizationNote()
            ));
        }

        BigDecimal shipping = BigDecimal.ZERO;
        if (subtotal.compareTo(BigDecimal.ZERO) > 0) {
            shipping = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? BigDecimal.ZERO : STANDARD_SHIPPING_FEE;
        }

        BigDecimal grandTotal = subtotal.add(shipping);

        OrderSummaryResponse summary = new OrderSummaryResponse(
                subtotal,
                shipping,
                totalProducts,
                grandTotal
        );

        return new CartResponse(itemResponses, summary);
    }

    /**
     * Updates quantity of a product in the logged-in user's cart.
     * Quantity of 0 removes the item.
     * Rejects quantities above stock.
     */
    @Transactional
    public CartResponse updateCartItem(User user, Long productId, int newQuantity) {
        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID must be provided");
        }

        if (newQuantity <= 0) {
            cartItemRepository.deleteByUserIdAndProductId(user.getId(), productId);
            return getCart(user);
        }

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Product not found with ID: " + productId));

        if (newQuantity > product.getStock()) {
            throw new AuthException(HttpStatus.BAD_REQUEST,
                    "Requested quantity (" + newQuantity + ") exceeds available stock (" + product.getStock() + ")");
        }

        CartItem item = cartItemRepository.findByUserAndProduct(user, product)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Product is not in your cart"));

        item.setQuantity(newQuantity);
        cartItemRepository.save(item);

        return getCart(user);
    }

    /**
     * Removes a product from the logged-in user's cart.
     */
    @Transactional
    public CartResponse removeFromCart(User user, Long productId) {
        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID must be provided");
        }

        cartItemRepository.deleteByUserIdAndProductId(user.getId(), productId);
        return getCart(user);
    }

    /**
     * Returns the sum of quantities in the logged-in user's cart.
     */
    @Transactional(readOnly = true)
    public CartCountResponse getCartCount(User user) {
        int count = cartItemRepository.sumQuantityByUserId(user.getId());
        return new CartCountResponse(count);
    }
}
