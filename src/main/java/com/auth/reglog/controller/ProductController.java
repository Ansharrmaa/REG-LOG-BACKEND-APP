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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
        description = "Returns logged-in username and products, optionally filtered by category. Requires authentication."
    )
    public ResponseEntity<ProductCatalogResponse> getAllProducts(
            @Parameter(description = "Filter by category name (optional)")
            @RequestParam(value = "category", required = false) String category,
            @Parameter(description = "Filter by category ID (optional)")
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            HttpServletRequest request
    ) {
        // Extract logged-in username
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

        List<ProductResponse> products = productService.getAllProducts(category, categoryId);
        ProductCatalogResponse response = new ProductCatalogResponse(username, products);
        return ResponseEntity.ok(response);
    }
}
