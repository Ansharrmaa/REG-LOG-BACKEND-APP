package com.auth.reglog.repository;

import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderStatus;
import com.auth.reglog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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

    List<Order> findByStatusAndExpiresAtBefore(OrderStatus status, Instant cutoff);
}
