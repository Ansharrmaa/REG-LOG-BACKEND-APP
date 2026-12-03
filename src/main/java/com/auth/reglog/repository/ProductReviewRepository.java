package com.auth.reglog.repository;

import com.auth.reglog.entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    List<ProductReview> findByProductIdOrderByCreatedAtDesc(Long productId);

    Optional<ProductReview> findByProductIdAndUserId(Long productId, Long userId);

    @Query("SELECT r.product.id, AVG(r.rating), COUNT(r) FROM ProductReview r GROUP BY r.product.id")
    List<Object[]> findAllProductRatingAggregates();
}
