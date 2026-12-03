package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.AdminAddProductRequest;
import com.auth.reglog.dto.request.AdminUpdateProductRequest;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.service.RagChatService;
import com.auth.reglog.service.StockAlertService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin service for adding and soft-deleting catalog products.
 */
@Service
public class AdminProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CartItemRepository cartItemRepository;
    private final StockAlertService stockAlertService;
    private final ObjectProvider<RagChatService> ragChatServiceProvider;

    public AdminProductService(ProductRepository productRepository,
                               CategoryRepository categoryRepository,
                               CartItemRepository cartItemRepository,
                               StockAlertService stockAlertService,
                               ObjectProvider<RagChatService> ragChatServiceProvider) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.cartItemRepository = cartItemRepository;
        this.stockAlertService = stockAlertService;
        this.ragChatServiceProvider = ragChatServiceProvider;
    }

    private void triggerRagCatalogSync() {
        RagChatService rag = ragChatServiceProvider != null ? ragChatServiceProvider.getIfAvailable() : null;
        if (rag != null) {
            rag.syncCatalogAsync();
        }
    }

    @Transactional
    public ProductResponse addProduct(AdminAddProductRequest req) {
        if (req.getPrice() == null || req.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Price must be greater than zero");
        }
        if (req.getStock() == null || req.getStock() < 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Stock cannot be negative");
        }

        Category category = resolveCategory(req.getCategoryId(), req.getCategory());

        Product product = new Product();
        product.setName(req.getName().trim());
        product.setDescription(req.getDescription().trim());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());
        product.setCategory(category);
        product.setDeleted(false);
        if (req.getAudience() != null && !req.getAudience().isBlank()) {
            product.setAudience(req.getAudience().trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (req.getOccasion() != null && !req.getOccasion().isBlank()) {
            product.setOccasion(req.getOccasion().trim());
        }

        List<String> incomingUrls = normalizeImageUrls(req.getImageUrls(), req.getImageUrl());
        if (incomingUrls.isEmpty()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "At least one product image link is required");
        }
        applyImagesToProduct(product, incomingUrls);

        Product saved = productRepository.save(product);
        triggerRagCatalogSync();

        return toProductResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listActiveProducts() {
        return productRepository.findByDeletedFalseOrderByIdDesc()
                .stream()
                .map(this::toProductResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts(int threshold) {
        int safeThreshold = Math.max(0, threshold);
        return productRepository.findByDeletedFalseAndStockLessThanEqualOrderByStockAsc(safeThreshold)
                .stream()
                .map(this::toProductResponse)
                .toList();
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, AdminUpdateProductRequest req) {
        if (productId == null || productId <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Valid product ID is required");
        }
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        if (req.getPrice() == null || req.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Price must be greater than zero");
        }
        if (req.getStock() == null || req.getStock() < 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Stock cannot be negative");
        }

        int previousStock = product.getStock();

        product.setName(req.getName().trim());
        product.setDescription(req.getDescription().trim());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());

        if (req.getAudience() != null && !req.getAudience().isBlank()) {
            product.setAudience(req.getAudience().trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (req.getOccasion() != null) {
            product.setOccasion(req.getOccasion().isBlank() ? null : req.getOccasion().trim());
        }

        if (req.getCategoryId() != null || (req.getCategory() != null && !req.getCategory().isBlank())) {
            product.setCategory(resolveCategory(req.getCategoryId(), req.getCategory()));
        }

        List<String> incomingUrls = normalizeImageUrls(req.getImageUrls(), req.getImageUrl());
        if (!incomingUrls.isEmpty()) {
            applyImagesToProduct(product, incomingUrls);
        }

        Product saved = productRepository.save(product);
        ProductResponse response = toProductResponse(saved);
        if (previousStock <= 0 && saved.getStock() > 0) {
            int notifiedCount = stockAlertService.notifyPendingSubscribersOnRestock(saved);
            response.setNotifiedSubscribersCount(notifiedCount);
        }
        triggerRagCatalogSync();
        return response;
    }

    private List<String> normalizeImageUrls(List<String> imageUrls, String fallbackSingleUrl) {
        List<String> cleaned = new ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (u != null && !u.isBlank() && !cleaned.contains(u.trim())) {
                    cleaned.add(u.trim());
                }
            }
        }
        if (cleaned.isEmpty() && fallbackSingleUrl != null && !fallbackSingleUrl.isBlank()) {
            cleaned.add(fallbackSingleUrl.trim());
        }
        return cleaned;
    }

    private void applyImagesToProduct(Product product, List<String> urls) {
        product.getImages().clear();
        for (String url : urls) {
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setImageUrl(url);
            product.getImages().add(img);
        }
    }

    private ProductResponse toProductResponse(Product p) {
        List<String> urls = p.getImages() == null
                ? List.of()
                : p.getImages().stream()
                        .map(ProductImage::getImageUrl)
                        .filter(u -> u != null && !u.isBlank())
                        .toList();
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStock(),
                p.getCategory() != null ? p.getCategory().getName() : "",
                p.getCategory() != null ? p.getCategory().getId() : null,
                urls,
                p.getAudience() != null ? p.getAudience() : "WOMEN",
                p.getOccasion()
        );
    }

    /**
     * Soft-deletes a product so old order items remain readable,
     * and deletes the product from all customer shopping carts.
     */
    @Transactional
    public void deleteProduct(Long productId) {
        if (productId == null || productId <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Valid product ID is required");
        }

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        // Remove deleted product from every customer's cart
        cartItemRepository.deleteAllByProductId(productId);

        // Soft-delete so past order items preserve full readability
        product.setDeleted(true);
        product.setStock(0);
        productRepository.save(product);
        triggerRagCatalogSync();
    }

    private Category resolveCategory(Long categoryId, String categoryName) {
        if (categoryId != null) {
            return categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Unknown category ID: " + categoryId));
        }
        if (categoryName != null && !categoryName.isBlank()) {
            return categoryRepository.findByNameIgnoreCase(categoryName.trim())
                    .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Unknown category: " + categoryName.trim()));
        }
        throw new AuthException(HttpStatus.BAD_REQUEST, "Category is required");
    }
}
