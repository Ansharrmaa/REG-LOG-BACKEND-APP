package com.auth.reglog.repository;

import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.PaymentProvider;
import com.auth.reglog.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByProviderOrderId(String providerOrderId);

    Optional<Payment> findByProviderAndProviderOrderId(PaymentProvider provider, String providerOrderId);

    List<Payment> findByOrderOrderByAttemptNumberDesc(Order order);

    List<Payment> findByStatusInAndCreatedAtBefore(List<PaymentStatus> statuses, Instant cutoff);
}
