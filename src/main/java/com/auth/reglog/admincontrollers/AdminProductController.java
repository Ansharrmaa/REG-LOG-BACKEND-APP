package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminAuditLogService;
import com.auth.reglog.adminservices.AdminProductService;
import com.auth.reglog.adminservices.AdminProductService.BulkProductUpdateItem;
import com.auth.reglog.dto.request.AdminAddProductRequest;
import com.auth.reglog.dto.request.AdminUpdateProductRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.exception.AuthException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/admin/products")
public class AdminProductController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;

    private final AdminProductService adminProductService;
    private AdminAuditLogService auditLogService;

    public AdminProductController(AdminProductService adminProductService) {
        this.adminProductService = adminProductService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAuditLogService(AdminAuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> listProducts() {
        List<ProductResponse> products = adminProductService.listActiveProducts();
        return ResponseEntity.ok(ApiResponse.of("Products retrieved", products));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse> lowStockProducts(
            @RequestParam(name = "threshold", defaultValue = "5") int threshold
    ) {
        List<ProductResponse> lowStock = adminProductService.getLowStockProducts(threshold);
        return ResponseEntity.ok(ApiResponse.of("Low-stock products retrieved", lowStock));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> addProduct(@Valid @RequestBody AdminAddProductRequest request) {
        ProductResponse created = adminProductService.addProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Product added successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateProduct(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminUpdateProductRequest request
    ) {
        ProductResponse updated = adminProductService.updateProduct(id, request);
        return ResponseEntity.ok(ApiResponse.of("Product updated successfully", updated));
    }

    @PutMapping("/bulk")
    public ResponseEntity<ApiResponse> bulkUpdateProducts(@RequestBody List<BulkProductUpdateItem> items) {
        List<ProductResponse> updated = adminProductService.bulkUpdateProducts(items);
        if (auditLogService != null) {
            auditLogService.record("BULK_UPDATE_PRODUCTS", "PRODUCT", "batch", "Updated " + updated.size() + " products");
        }
        return ResponseEntity.ok(ApiResponse.of("Bulk inventory update applied", updated));
    }

    @GetMapping(value = "/export-csv", produces = "text/csv")
    public ResponseEntity<String> exportProductsCsv() {
        String csv = adminProductService.exportProductsCsv();
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"siya-vastra-catalog.csv\"")
                .body(csv);
    }

    @PostMapping("/import-csv")
    public ResponseEntity<ApiResponse> importProductsCsv(@RequestBody Map<String, String> body) {
        String csv = body != null ? body.get("csv") : null;
        Map<String, Object> summary = adminProductService.importProductsCsv(csv);
        if (auditLogService != null) {
            auditLogService.record(
                    "IMPORT_PRODUCTS_CSV",
                    "PRODUCT",
                    "csv",
                    "Created=" + summary.get("createdCount") + ", Updated=" + summary.get("updatedCount")
            );
        }
        return ResponseEntity.ok(ApiResponse.of("CSV import completed", summary));
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse> uploadProductImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Please select an image file to upload");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Image size must not exceed 5 MB");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.jpg";
        int dotIdx = originalName.lastIndexOf('.');
        String ext = dotIdx >= 0 ? originalName.substring(dotIdx + 1).toLowerCase(Locale.ROOT) : "jpg";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Supported formats: JPG, PNG, WEBP, GIF");
        }

        try {
            Path targetDir = Paths.get("uploads", "products").toAbsolutePath().normalize();
            Files.createDirectories(targetDir);
            String filename = "prod-" + UUID.randomUUID() + "." + ext;
            Path destination = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

            String imageUrl = "/uploads/products/" + filename;
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.of("Image uploaded successfully", Map.of("imageUrl", imageUrl)));
        } catch (IOException ex) {
            throw new AuthException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store uploaded image");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteProduct(@PathVariable("id") Long id) {
        adminProductService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.of("Product deleted and removed from all carts", null));
    }
}
