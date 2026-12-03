package com.auth.reglog.repository;

import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByOrderNumberAndUser(String orderNumber, User user);

    List<Order> findByUserOrderByCreatedAtDesc(User user);

    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.items i " +
           "LEFT JOIN FETCH i.product p " +
           "WHERE o.user = :user AND o.status IN :statuses " +
           "ORDER BY o.createdAt DESC")
    List<Order> findOrdersWithItemsByUserAndStatuses(@Param("user") User user,
                                                     @Param("statuses") List<OrderStatus> statuses);

    @Query("SELECT DISTINCT o FROM Order o " +
           "LEFT JOIN FETCH o.items i " +
           "LEFT JOIN FETCH i.product p " +
           "WHERE o.status IN :statuses " +
           "ORDER BY o.createdAt DESC")
    List<Order> findAllOrdersWithItemsByStatuses(@Param("statuses") List<OrderStatus> statuses);

    @Query("SELECT COUNT(o) > 0 FROM Order o JOIN o.items oi " +
           "WHERE o.user = :user AND oi.product.id = :productId AND o.status IN :statuses")
    boolean hasUserPurchasedProduct(@Param("user") User user,
                                    @Param("productId") Long productId,
                                    @Param("statuses") List<OrderStatus> statuses);

    List<Order> findByStatusAndExpiresAtBefore(OrderStatus status, Instant cutoff);

    // Database-level aggregate queries counting ONLY SUCCESS orders
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS " +
           "AND o.createdAt >= :start AND o.createdAt < :end")
    BigDecimal sumSuccessfulRevenueBetween(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT COUNT(o) FROM Order o " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS " +
           "AND o.createdAt >= :start AND o.createdAt < :end")
    long countSuccessfulOrdersBetween(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS")
    BigDecimal sumOverallSuccessfulRevenue();

    @Query("SELECT COUNT(o) FROM Order o " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS")
    long countOverallSuccessfulOrders();

    @Query("SELECT c.name, COALESCE(SUM(oi.quantity), 0), COALESCE(SUM(oi.itemTotal), 0) " +
           "FROM OrderItem oi JOIN oi.order o JOIN oi.product p JOIN p.category c " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS " +
           "AND o.createdAt >= :start AND o.createdAt < :end " +
           "GROUP BY c.id, c.name " +
           "ORDER BY SUM(oi.quantity) DESC")
    List<Object[]> sumCategorySalesBetween(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT c.name, COALESCE(SUM(oi.quantity), 0), COALESCE(SUM(oi.itemTotal), 0) " +
           "FROM OrderItem oi JOIN oi.order o JOIN oi.product p JOIN p.category c " +
           "WHERE o.status = com.auth.reglog.entity.OrderStatus.SUCCESS " +
           "GROUP BY c.id, c.name " +
           "ORDER BY SUM(oi.quantity) DESC")
    List<Object[]> sumOverallCategorySales();

    List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(Instant start, Instant end);

    List<Order> findAllByOrderByCreatedAtAsc();
}
