package com.auth.reglog.adminservices;

import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Service for administrative tasks and dashboard statistics.
 */
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public AdminService(UserRepository userRepository, ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalProducts", productRepository.countByDeletedFalse());
        stats.put("status", "System Operational");
        return stats;
    }
}
