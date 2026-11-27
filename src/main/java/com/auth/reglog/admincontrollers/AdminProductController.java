package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminProductService;
import com.auth.reglog.dto.request.AdminAddProductRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.ProductResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/products")
public class AdminProductController {

    private final AdminProductService adminProductService;

    public AdminProductController(AdminProductService adminProductService) {
        this.adminProductService = adminProductService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> addProduct(@Valid @RequestBody AdminAddProductRequest request) {
        ProductResponse created = adminProductService.addProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Product added successfully", created));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteProduct(@PathVariable("id") Long id) {
        adminProductService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.of("Product deleted and removed from all carts", null));
    }
}
