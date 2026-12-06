package com.auth.reglog.service;

import com.auth.reglog.dto.response.CategoryResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.ProductReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Service layer for product catalog operations.
 * Filtering logic is performed directly in the database.
 */
@Service
public class ProductService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductReviewRepository productReviewRepository;

    public ProductService(CategoryRepository categoryRepository,
                          ProductRepository productRepository,
                          ProductReviewRepository productReviewRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productReviewRepository = productReviewRepository;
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
        return getAllProducts(category, categoryId, query, minPrice, maxPrice, inStockOnly, sort, audience, occasion, null, null);
    }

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
            String occasion,
            String originState,
            Boolean includeStateArchive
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

        if (originState != null && !originState.isBlank()) {
            String targetState = originState.trim().toLowerCase(Locale.ROOT);
            stream = stream.filter(p ->
                    p.getOriginState() != null && p.getOriginState().trim().toLowerCase(Locale.ROOT).equals(targetState)
            );
        } else if (!Boolean.TRUE.equals(includeStateArchive) && (query == null || query.isBlank())) {
            // Unify in-stock Heritage items with HomePage catalog; hide out-of-stock unphotographed archive items
            stream = stream.filter(p -> p.getStock() > 0 && p.getImages() != null && !p.getImages().isEmpty());
        }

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
            String[] tokens = Arrays.stream(query.trim().toLowerCase(Locale.ROOT).split("\\s+"))
                    .filter(t -> !t.isBlank())
                    .toArray(String[]::new);
            if (tokens.length > 0) {
                stream = stream.filter(p -> {
                    String haystack = String.join(" ",
                            p.getName() != null ? p.getName() : "",
                            p.getDescription() != null ? p.getDescription() : "",
                            p.getOccasion() != null ? p.getOccasion() : "",
                            p.getAudience() != null ? p.getAudience() : "",
                            p.getCategory() != null && p.getCategory().getName() != null
                                    ? p.getCategory().getName() : ""
                    ).toLowerCase(Locale.ROOT);
                    return Arrays.stream(tokens).allMatch(haystack::contains);
                });
            }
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

        Map<Long, RatingStats> ratingMap = loadRatingStatsMap();

        if (sort != null && !sort.isBlank()) {
            switch (sort.trim().toLowerCase(Locale.ROOT)) {
                case "price_asc" -> stream = stream.sorted(Comparator.comparing(Product::getPrice));
                case "price_desc" -> stream = stream.sorted(Comparator.comparing(Product::getPrice).reversed());
                case "newest" -> stream = stream.sorted(
                        Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                                .reversed()
                );
                case "top_rated" -> stream = stream.sorted((a, b) -> {
                    RatingStats ra = ratingMap.getOrDefault(a.getId(), RatingStats.EMPTY);
                    RatingStats rb = ratingMap.getOrDefault(b.getId(), RatingStats.EMPTY);
                    int cmp = Double.compare(rb.averageRating(), ra.averageRating());
                    if (cmp != 0) return cmp;
                    cmp = Long.compare(rb.reviewCount(), ra.reviewCount());
                    return cmp != 0 ? cmp : Long.compare(a.getId(), b.getId());
                });
                default -> stream = stream.sorted(Comparator.comparing(Product::getId));
            }
        }

        return stream.map(product -> toProductResponse(product, ratingMap.get(product.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + id));
        RatingStats stats = loadRatingStatsMap().get(product.getId());
        return toProductResponse(product, stats);
    }

    public ProductResponse toProductResponse(Product product) {
        return toProductResponse(product, null);
    }

    public ProductResponse toProductResponse(Product product, RatingStats ratingStats) {
        List<String> imageUrls = product.getImages()
                .stream()
                .map(ProductImage::getImageUrl)
                .toList();

        ProductResponse response = new ProductResponse(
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
        response.setOriginState(product.getOriginState());
        if (ratingStats != null) {
            response.setAverageRating(ratingStats.averageRating());
            response.setReviewCount(ratingStats.reviewCount());
        }
        return response;
    }

    private Map<Long, RatingStats> loadRatingStatsMap() {
        Map<Long, RatingStats> map = new HashMap<>();
        for (Object[] row : productReviewRepository.findAllProductRatingAggregates()) {
            if (row[0] instanceof Number productIdNum) {
                double avg = row[1] instanceof Number avgNum ? Math.round(avgNum.doubleValue() * 10.0) / 10.0 : 0.0;
                long count = row[2] instanceof Number countNum ? countNum.longValue() : 0L;
                map.put(productIdNum.longValue(), new RatingStats(avg, count));
            }
        }
        return map;
    }

    public record RatingStats(double averageRating, long reviewCount) {
        public static final RatingStats EMPTY = new RatingStats(0.0, 0L);
    }
}
