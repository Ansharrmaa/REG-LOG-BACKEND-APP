package com.auth.reglog.controller;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.CategoryResponse;
import com.auth.reglog.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for product categories.
 * All endpoints require authentication (enforced by SecurityConfig.anyRequest().authenticated()).
 */
@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Product category operations")
public class CategoryController {

    private final ProductService productService;

    public CategoryController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "List all categories", description = "Returns all product categories. Requires authentication.")
    public ResponseEntity<ApiResponse> getAllCategories() {
        List<CategoryResponse> categories = productService.getAllCategories();
        return ResponseEntity.ok(ApiResponse.of("Categories retrieved successfully", categories));
    }
}
