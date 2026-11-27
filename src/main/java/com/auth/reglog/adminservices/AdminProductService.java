package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.AdminAddProductRequest;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Admin service for adding and soft-deleting catalog products.
 */
@Service
public class AdminProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CartItemRepository cartItemRepository;

    public AdminProductService(ProductRepository productRepository,
                               CategoryRepository categoryRepository,
                               CartItemRepository cartItemRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.cartItemRepository = cartItemRepository;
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

        ProductImage img = new ProductImage();
        img.setProduct(product);
        img.setImageUrl(req.getImageUrl().trim());
        product.getImages().add(img);

        Product saved = productRepository.save(product);

        return new ProductResponse(
            saved.getId(),
            saved.getName(),
            saved.getDescription(),
            saved.getPrice(),
            saved.getStock(),
            saved.getCategory().getName(),
            saved.getCategory().getId(),
            List.of(req.getImageUrl().trim())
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
