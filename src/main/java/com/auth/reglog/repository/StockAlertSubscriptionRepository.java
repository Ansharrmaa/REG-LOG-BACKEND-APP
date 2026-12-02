package com.auth.reglog.repository;

import com.auth.reglog.entity.StockAlertSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockAlertSubscriptionRepository extends JpaRepository<StockAlertSubscription, Long> {

    boolean existsByProductIdAndEmailIgnoreCaseAndNotifiedFalse(Long productId, String email);

    List<StockAlertSubscription> findByProductIdAndNotifiedFalse(Long productId);
}
