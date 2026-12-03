package com.auth.reglog.repository;

import com.auth.reglog.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByDeletedFalse();

    List<Product> findByDeletedFalseOrderByIdDesc();

    List<Product> findByDeletedFalseAndStockLessThanEqualOrderByStockAsc(int threshold);

    List<Product> findByCategoryIdAndDeletedFalse(Long categoryId);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND LOWER(p.category.name) = LOWER(:categoryName)")
    List<Product> findByCategoryNameIgnoreCaseAndDeletedFalse(@Param("categoryName") String categoryName);

    Optional<Product> findByIdAndDeletedFalse(Long id);

    Optional<Product> findFirstByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    long countByDeletedFalse();

    List<Product> findByCategoryId(Long categoryId);

    @Query("SELECT p FROM Product p WHERE LOWER(p.category.name) = LOWER(:categoryName)")
    List<Product> findByCategoryNameIgnoreCase(@Param("categoryName") String categoryName);

    /**
     * Atomically deducts stock only if sufficient stock remains.
     * Prevents concurrent overselling; returns 1 on success, 0 if stock insufficient.
     */
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity WHERE p.id = :productId AND p.stock >= :quantity")
    int deductStockAtomically(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock + :quantity WHERE p.id = :productId")
    int restoreStockAtomically(@Param("productId") Long productId, @Param("quantity") int quantity);
}
