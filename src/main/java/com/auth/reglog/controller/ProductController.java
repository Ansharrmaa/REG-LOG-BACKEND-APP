package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ProductCatalogResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * REST controller for products.
 * Requires logged-in user with valid authToken cookie.
 */
@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product catalog operations")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(
        summary = "List all products",
        description = "Returns products optionally filtered by category, search query, price bounds, availability, and sort order."
    )
    public ResponseEntity<ProductCatalogResponse> getAllProducts(
            @Parameter(description = "Filter by category name (optional)")
            @RequestParam(value = "category", required = false) String category,
            @Parameter(description = "Filter by category ID (optional)")
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "Search query across product name, description, and category")
            @RequestParam(value = "q", required = false) String q,
            @Parameter(description = "Minimum price filter")
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price filter")
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @Parameter(description = "Only include in-stock products")
            @RequestParam(value = "inStockOnly", required = false) Boolean inStockOnly,
            @Parameter(description = "Sort order: price_asc, price_desc, newest")
            @RequestParam(value = "sort", required = false) String sort,
            HttpServletRequest request
    ) {
        // Extract logged-in username if authenticated
        String username = "anonymous";
        Object userObj = request.getAttribute("currentUser");
        if (userObj instanceof User u) {
            username = u.getUsername();
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                username = auth.getName();
            }
        }

        List<ProductResponse> products = productService.getAllProducts(
                category, categoryId, q, minPrice, maxPrice, inStockOnly, sort
        );
        ProductCatalogResponse response = new ProductCatalogResponse(username, products);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product detail", description = "Returns detailed product information by ID.")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }
}
