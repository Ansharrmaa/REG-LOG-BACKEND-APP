package com.auth.reglog.service;

import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.StockAlertSubscription;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.StockAlertSubscriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class StockAlertService {

    private final StockAlertSubscriptionRepository subscriptionRepository;
    private final ProductRepository productRepository;
    private final EmailService emailService;

    public StockAlertService(
            StockAlertSubscriptionRepository subscriptionRepository,
            ProductRepository productRepository,
            EmailService emailService
    ) {
        this.subscriptionRepository = subscriptionRepository;
        this.productRepository = productRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Map<String, Object> subscribe(Long productId, String rawEmail, String rawCustomerName) {
        if (productId == null || productId <= 0) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Valid product ID is required");
        }
        String cleanEmail = rawEmail != null ? rawEmail.trim().toLowerCase(Locale.ROOT) : "";
        if (cleanEmail.isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Email address is required");
        }

        Product product = productRepository.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Product not found with ID: " + productId));

        if (product.getStock() > 0) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "This creation is currently back in stock and ready to add to your bag."
            );
        }

        boolean alreadySubscribed = subscriptionRepository
                .existsByProductIdAndEmailIgnoreCaseAndNotifiedFalse(productId, cleanEmail);

        if (!alreadySubscribed) {
            StockAlertSubscription sub = new StockAlertSubscription();
            sub.setProduct(product);
            sub.setEmail(cleanEmail);
            if (rawCustomerName != null && !rawCustomerName.isBlank()) {
                sub.setCustomerName(rawCustomerName.trim());
            }
            sub.setNotified(false);
            subscriptionRepository.save(sub);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subscribed", true);
        result.put("alreadySubscribed", alreadySubscribed);
        result.put("productId", product.getId());
        result.put("productName", product.getName());
        result.put("email", cleanEmail);
        result.put(
                "message",
                alreadySubscribed
                        ? "You're already on the priority Back-in-Stock list for \"" + product.getName() + "\"."
                        : "Alert active! We will email " + cleanEmail + " the moment \"" + product.getName() + "\" is restocked."
        );
        return result;
    }

    @Transactional(readOnly = true)
    public boolean isSubscribed(Long productId, String rawEmail) {
        if (productId == null || rawEmail == null || rawEmail.isBlank()) {
            return false;
        }
        return subscriptionRepository.existsByProductIdAndEmailIgnoreCaseAndNotifiedFalse(
                productId,
                rawEmail.trim().toLowerCase(Locale.ROOT)
        );
    }

    @Transactional
    public int notifyPendingSubscribersOnRestock(Product restockedProduct) {
        if (restockedProduct == null || restockedProduct.getId() == null || restockedProduct.getStock() <= 0) {
            return 0;
        }
        List<StockAlertSubscription> pending =
                subscriptionRepository.findByProductIdAndNotifiedFalse(restockedProduct.getId());
        if (pending.isEmpty()) {
            return 0;
        }

        Instant now = Instant.now();
        for (StockAlertSubscription sub : pending) {
            emailService.sendBackInStockEmail(sub.getEmail(), sub.getCustomerName(), restockedProduct);
            sub.setNotified(true);
            sub.setNotifiedAt(now);
        }
        subscriptionRepository.saveAll(pending);
        return pending.size();
    }
}
