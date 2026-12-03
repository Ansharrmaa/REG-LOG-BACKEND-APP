package com.auth.reglog.service;

import com.auth.reglog.dto.response.CategoryResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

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
        return getAllProducts(category, categoryId, null, null, null, null, null, null, null);
    }

    /**
     * Returns products filtered by category, search query, price band, stock availability, and sort order.
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts(
            String category,
            Long categoryId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            String sort
    ) {
        return getAllProducts(category, categoryId, query, minPrice, maxPrice, inStockOnly, sort, null, null);
    }

    /**
     * Returns products filtered by category, query, price band, availability, sort order, audience (WOMEN/MEN/UNISEX), and occasion.
     */
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts(
            String category,
            Long categoryId,
            String query,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            String sort,
            String audience,
            String occasion
    ) {
        List<Product> products;

        if (category != null && !category.isBlank()) {
            products = productRepository.findByCategoryNameIgnoreCaseAndDeletedFalse(category.trim());
        } else if (categoryId != null) {
            products = productRepository.findByCategoryIdAndDeletedFalse(categoryId);
        } else {
            products = productRepository.findByDeletedFalse();
        }

        Stream<Product> stream = products.stream();

        if (audience != null && !audience.isBlank() && !"ALL".equalsIgnoreCase(audience.trim())) {
            String targetAudience = audience.trim().toUpperCase(Locale.ROOT);
            stream = stream.filter(p -> {
                String itemAudience = p.getAudience() != null ? p.getAudience().toUpperCase(Locale.ROOT) : "WOMEN";
                if ("WOMEN".equals(targetAudience) || "MEN".equals(targetAudience)) {
                    return targetAudience.equals(itemAudience) || "UNISEX".equals(itemAudience);
                }
                return targetAudience.equals(itemAudience);
            });
        }

        if (occasion != null && !occasion.isBlank() && !"ALL".equalsIgnoreCase(occasion.trim())) {
            String targetOccasion = occasion.trim().toLowerCase(Locale.ROOT);
            stream = stream.filter(p ->
                    p.getOccasion() != null && p.getOccasion().trim().toLowerCase(Locale.ROOT).equals(targetOccasion)
            );
        }

        if (query != null && !query.isBlank()) {
            String needle = query.trim().toLowerCase(Locale.ROOT);
            stream = stream.filter(p ->
                    (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains(needle)) ||
                    (p.getDescription() != null && p.getDescription().toLowerCase(Locale.ROOT).contains(needle)) ||
                    (p.getOccasion() != null && p.getOccasion().toLowerCase(Locale.ROOT).contains(needle)) ||
                    (p.getCategory() != null && p.getCategory().getName() != null
                            && p.getCategory().getName().toLowerCase(Locale.ROOT).contains(needle))
            );
        }

        if (minPrice != null) {
            stream = stream.filter(p -> p.getPrice() != null && p.getPrice().compareTo(minPrice) >= 0);
        }

        if (maxPrice != null) {
            stream = stream.filter(p -> p.getPrice() != null && p.getPrice().compareTo(maxPrice) <= 0);
        }

        if (Boolean.TRUE.equals(inStockOnly)) {
            stream = stream.filter(p -> p.getStock() > 0);
        }

        if (sort != null && !sort.isBlank()) {
            switch (sort.trim().toLowerCase(Locale.ROOT)) {
                case "price_asc" -> stream = stream.sorted(Comparator.comparing(Product::getPrice));
                case "price_desc" -> stream = stream.sorted(Comparator.comparing(Product::getPrice).reversed());
                case "newest" -> stream = stream.sorted(
                        Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                                .reversed()
                );
                default -> stream = stream.sorted(Comparator.comparing(Product::getId));
            }
        }

        return stream.map(this::toProductResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + id));
        return toProductResponse(product);
    }

    public ProductResponse toProductResponse(Product product) {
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
                imageUrls,
                product.getAudience() != null ? product.getAudience() : "WOMEN",
                product.getOccasion()
        );
    }
}
