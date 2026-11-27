package com.auth.reglog.service;

import com.auth.reglog.dto.response.CategoryResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service layer for product catalog operations.
 * Filtering logic is performed directly in the database.
 */
@Service
public class ProductService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public ProductService(CategoryRepository categoryRepository,
                          ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    /**
     * Returns all product categories.
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByOrderByIdAsc()
                .stream()
                .map(cat -> new CategoryResponse(cat.getId(), cat.getName()))
                .toList();
    }

    /**
     * Returns all category names as strings.
     */
    @Transactional(readOnly = true)
    public List<String> getAllCategoryNames() {
        return categoryRepository.findAllByOrderByIdAsc()
                .stream()
                .map(Category::getName)
                .toList();
    }

    /**
     * Returns all products, optionally filtered by category name or category ID.
     * All filtering is executed in the database, not in memory.
     *
     * @param category   optional category name filter
     * @param categoryId optional category ID filter
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts(String category, Long categoryId) {
        List<Product> products;

        if (category != null && !category.isBlank()) {
            products = productRepository.findByCategoryNameIgnoreCaseAndDeletedFalse(category.trim());
        } else if (categoryId != null) {
            products = productRepository.findByCategoryIdAndDeletedFalse(categoryId);
        } else {
            products = productRepository.findByDeletedFalse();
        }

        return products.stream()
                .map(this::toProductResponse)
                .toList();
    }

    private ProductResponse toProductResponse(Product product) {
        List<String> imageUrls = product.getImages()
                .stream()
                .map(ProductImage::getImageUrl)
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getCategory().getName(),
                product.getCategory().getId(),
                imageUrls
        );
    }
}
