package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for products.
 * All endpoints require authentication (enforced by SecurityConfig.anyRequest().authenticated()).
 */
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product catalog operations")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(
        summary = "List all products",
        description = "Returns all products, optionally filtered by category. Requires authentication."
    )
    public ResponseEntity<ApiResponse> getAllProducts(
            @Parameter(description = "Filter by category ID (optional)")
            @RequestParam(value = "categoryId", required = false) Long categoryId
    ) {
        List<ProductResponse> products = productService.getAllProducts(categoryId);
        return ResponseEntity.ok(ApiResponse.of("Products retrieved successfully", products));
    }
}
