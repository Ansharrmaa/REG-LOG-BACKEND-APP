package com.auth.reglog.service;

import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.User;
import com.auth.reglog.entity.WishlistItem;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.WishlistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Manages persisted user wishlists.
 */
@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public WishlistService(WishlistRepository wishlistRepository,
                           ProductRepository productRepository,
                           ProductService productService) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getWishlist(User user) {
        List<ProductResponse> products = wishlistRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(WishlistItem::getProduct)
                .filter(p -> p != null && !p.isDeleted())
                .map(productService::toProductResponse)
                .toList();

        List<Long> productIds = products.stream().map(ProductResponse::getId).toList();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("products", products);
        payload.put("productIds", productIds);
        return payload;
    }

    @Transactional
    public Map<String, Object> toggleWishlist(User user, Long productId) {
        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID is required");
        }

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        Optional<WishlistItem> existing = wishlistRepository.findByUserAndProduct(user, product);
        boolean favorited;
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            favorited = false;
        } else {
            wishlistRepository.save(new WishlistItem(user, product));
            favorited = true;
        }

        Map<String, Object> result = getWishlist(user);
        result.put("favorited", favorited);
        return result;
    }

    @Transactional
    public Map<String, Object> removeFromWishlist(User user, Long productId) {
        if (productId == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Product ID is required");
        }
        productRepository.findById(productId)
                .ifPresent(product -> wishlistRepository.deleteByUserAndProduct(user, product));
        return getWishlist(user);
    }
}
