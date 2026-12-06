package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.AdminAddProductRequest;
import com.auth.reglog.dto.request.AdminUpdateProductRequest;
import com.auth.reglog.dto.response.ProductResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.CartItemRepository;
import com.auth.reglog.repository.CategoryRepository;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.service.RagChatService;
import com.auth.reglog.service.StockAlertService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin service for adding and soft-deleting catalog products.
 */
@Service
public class AdminProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CartItemRepository cartItemRepository;
    private final StockAlertService stockAlertService;
    private final ObjectProvider<RagChatService> ragChatServiceProvider;

    public AdminProductService(ProductRepository productRepository,
                               CategoryRepository categoryRepository,
                               CartItemRepository cartItemRepository,
                               StockAlertService stockAlertService,
                               ObjectProvider<RagChatService> ragChatServiceProvider) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.cartItemRepository = cartItemRepository;
        this.stockAlertService = stockAlertService;
        this.ragChatServiceProvider = ragChatServiceProvider;
    }

    private void triggerRagCatalogSync() {
        RagChatService rag = ragChatServiceProvider != null ? ragChatServiceProvider.getIfAvailable() : null;
        if (rag != null) {
            rag.syncCatalogAsync();
        }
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
        if (req.getAudience() != null && !req.getAudience().isBlank()) {
            product.setAudience(req.getAudience().trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (req.getOccasion() != null && !req.getOccasion().isBlank()) {
            product.setOccasion(req.getOccasion().trim());
        }

        List<String> incomingUrls = normalizeImageUrls(req.getImageUrls(), req.getImageUrl());
        if (incomingUrls.isEmpty()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "At least one product image link is required");
        }
        applyImagesToProduct(product, incomingUrls);

        Product saved = productRepository.save(product);
        triggerRagCatalogSync();

        return toProductResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listActiveProducts() {
        return productRepository.findByDeletedFalseOrderByIdDesc()
                .stream()
                .map(this::toProductResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts(int threshold) {
        int safeThreshold = Math.max(0, threshold);
        return productRepository.findByDeletedFalseAndStockLessThanEqualOrderByStockAsc(safeThreshold)
                .stream()
                .map(this::toProductResponse)
                .toList();
    }

    @Transactional
    public ProductResponse updateProduct(Long productId, AdminUpdateProductRequest req) {
        if (productId == null || productId <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Valid product ID is required");
        }
        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        if (req.getPrice() == null || req.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Price must be greater than zero");
        }
        if (req.getStock() == null || req.getStock() < 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Stock cannot be negative");
        }

        int previousStock = product.getStock();

        product.setName(req.getName().trim());
        product.setDescription(req.getDescription().trim());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());

        if (req.getAudience() != null && !req.getAudience().isBlank()) {
            product.setAudience(req.getAudience().trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (req.getOccasion() != null) {
            product.setOccasion(req.getOccasion().isBlank() ? null : req.getOccasion().trim());
        }

        if (req.getCategoryId() != null || (req.getCategory() != null && !req.getCategory().isBlank())) {
            product.setCategory(resolveCategory(req.getCategoryId(), req.getCategory()));
        }

        List<String> incomingUrls = normalizeImageUrls(req.getImageUrls(), req.getImageUrl());
        if (!incomingUrls.isEmpty()) {
            applyImagesToProduct(product, incomingUrls);
        }

        Product saved = productRepository.save(product);
        ProductResponse response = toProductResponse(saved);
        if (previousStock <= 0 && saved.getStock() > 0) {
            int notifiedCount = stockAlertService.notifyPendingSubscribersOnRestock(saved);
            response.setNotifiedSubscribersCount(notifiedCount);
        }
        triggerRagCatalogSync();
        return response;
    }

    private List<String> normalizeImageUrls(List<String> imageUrls, String fallbackSingleUrl) {
        List<String> cleaned = new ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (u != null && !u.isBlank() && !cleaned.contains(u.trim())) {
                    cleaned.add(u.trim());
                }
            }
        }
        if (cleaned.isEmpty() && fallbackSingleUrl != null && !fallbackSingleUrl.isBlank()) {
            cleaned.add(fallbackSingleUrl.trim());
        }
        return cleaned;
    }

    private void applyImagesToProduct(Product product, List<String> urls) {
        product.getImages().clear();
        for (String url : urls) {
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setImageUrl(url);
            product.getImages().add(img);
        }
    }

    private ProductResponse toProductResponse(Product p) {
        List<String> urls = p.getImages() == null
                ? List.of()
                : p.getImages().stream()
                        .map(ProductImage::getImageUrl)
                        .filter(u -> u != null && !u.isBlank())
                        .toList();
        ProductResponse res = new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStock(),
                p.getCategory() != null ? p.getCategory().getName() : "",
                p.getCategory() != null ? p.getCategory().getId() : null,
                urls,
                p.getAudience() != null ? p.getAudience() : "WOMEN",
                p.getOccasion()
        );
        res.setOriginState(p.getOriginState());
        return res;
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
        triggerRagCatalogSync();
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

    public record BulkProductUpdateItem(Long id, BigDecimal price, Integer stock) {}

    @Transactional
    public List<ProductResponse> bulkUpdateProducts(List<BulkProductUpdateItem> items) {
        if (items == null || items.isEmpty()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "No products selected for bulk update");
        }
        List<ProductResponse> updated = new ArrayList<>();
        for (BulkProductUpdateItem item : items) {
            if (item == null || item.id() == null) continue;
            Product product = productRepository.findByIdAndDeletedFalse(item.id())
                    .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found: #" + item.id()));
            int previousStock = product.getStock();
            if (item.price() != null) {
                if (item.price().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new AuthException(HttpStatus.BAD_REQUEST, "Price must be > 0 for product #" + item.id());
                }
                product.setPrice(item.price());
            }
            if (item.stock() != null) {
                if (item.stock() < 0) {
                    throw new AuthException(HttpStatus.BAD_REQUEST, "Stock cannot be negative for product #" + item.id());
                }
                product.setStock(item.stock());
            }
            Product saved = productRepository.save(product);
            ProductResponse res = toProductResponse(saved);
            if (previousStock <= 0 && saved.getStock() > 0) {
                res.setNotifiedSubscribersCount(stockAlertService.notifyPendingSubscribersOnRestock(saved));
            }
            updated.add(res);
        }
        triggerRagCatalogSync();
        return updated;
    }

    @Transactional(readOnly = true)
    public String exportProductsCsv() {
        List<Product> products = productRepository.findByDeletedFalseOrderByIdDesc();
        StringBuilder sb = new StringBuilder("id,name,category,audience,occasion,price,stock,description\n");
        for (Product p : products) {
            sb.append(p.getId()).append(',')
              .append(csvCell(p.getName())).append(',')
              .append(csvCell(p.getCategory() != null ? p.getCategory().getName() : "")).append(',')
              .append(csvCell(p.getAudience())).append(',')
              .append(csvCell(p.getOccasion())).append(',')
              .append(p.getPrice() != null ? p.getPrice().toPlainString() : "0").append(',')
              .append(p.getStock()).append(',')
              .append(csvCell(p.getDescription()))
              .append('\n');
        }
        return sb.toString();
    }

    @Transactional
    public java.util.Map<String, Object> importProductsCsv(String csvContent) {
        if (csvContent == null || csvContent.isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "CSV content is empty");
        }
        String[] lines = csvContent.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        int updatedCount = 0;
        int createdCount = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            List<String> cols = parseCsvLine(line);
            if (i == 0 && !cols.isEmpty() && "id".equalsIgnoreCase(cols.get(0).trim())) {
                continue;
            }
            if (cols.size() < 7) {
                errors.add("Row " + (i + 1) + ": expected at least 7 columns (id,name,category,audience,occasion,price,stock[,description])");
                continue;
            }
            try {
                String idRaw = cols.get(0).trim();
                String name = cols.get(1).trim();
                String categoryName = cols.get(2).trim();
                String audience = cols.get(3).trim();
                String occasion = cols.get(4).trim();
                BigDecimal price = new BigDecimal(cols.get(5).trim());
                int stock = Integer.parseInt(cols.get(6).trim());
                String description = cols.size() > 7 ? cols.get(7).trim() : name;

                if (price.compareTo(BigDecimal.ZERO) <= 0 || stock < 0) {
                    errors.add("Row " + (i + 1) + ": invalid price or stock");
                    continue;
                }

                if (!idRaw.isEmpty()) {
                    Long id = Long.parseLong(idRaw);
                    Product existing = productRepository.findByIdAndDeletedFalse(id).orElse(null);
                    if (existing != null) {
                        int prevStock = existing.getStock();
                        if (!name.isEmpty()) existing.setName(name);
                        if (!description.isEmpty()) existing.setDescription(description);
                        if (!categoryName.isEmpty()) existing.setCategory(resolveCategory(null, categoryName));
                        if (!audience.isEmpty()) existing.setAudience(audience.toUpperCase(java.util.Locale.ROOT));
                        existing.setOccasion(occasion.isEmpty() ? null : occasion);
                        existing.setPrice(price);
                        existing.setStock(stock);
                        Product saved = productRepository.save(existing);
                        if (prevStock <= 0 && saved.getStock() > 0) {
                            stockAlertService.notifyPendingSubscribersOnRestock(saved);
                        }
                        updatedCount++;
                        continue;
                    }
                }

                Category cat = resolveCategory(null, categoryName.isEmpty() ? "Sarees" : categoryName);
                Product created = new Product();
                created.setName(name);
                created.setDescription(description.isEmpty() ? name : description);
                created.setCategory(cat);
                created.setAudience(audience.isEmpty() ? "WOMEN" : audience.toUpperCase(java.util.Locale.ROOT));
                created.setOccasion(occasion.isEmpty() ? null : occasion);
                created.setPrice(price);
                created.setStock(stock);
                created.setDeleted(false);
                applyImagesToProduct(created, List.of("https://images.unsplash.com/photo-1610030469983-98e550d6193c?auto=format&fit=crop&w=900&q=80"));
                productRepository.save(created);
                createdCount++;
            } catch (Exception ex) {
                errors.add("Row " + (i + 1) + ": " + ex.getMessage());
            }
        }
        triggerRagCatalogSync();
        java.util.Map<String, Object> summary = new java.util.LinkedHashMap<>();
        summary.put("updatedCount", updatedCount);
        summary.put("createdCount", createdCount);
        summary.put("errors", errors);
        return summary;
    }

    private String csvCell(String val) {
        if (val == null) return "";
        String escaped = val.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (ch == '"') {
                    inQuotes = false;
                } else {
                    cur.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    result.add(cur.toString());
                    cur.setLength(0);
                } else {
                    cur.append(ch);
                }
            }
        }
        result.add(cur.toString());
        return result;
    }
}
