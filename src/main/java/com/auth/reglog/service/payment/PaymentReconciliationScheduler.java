package com.auth.reglog.service.payment;

import com.auth.reglog.entity.*;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Layer-3 Background Self-Healing Job:
 * 1. Reconciles stuck online INITIATED payments with their respective gateway APIs.
 * 2. Expires unpaid orders past their checkout window.
 */
@Component
public class PaymentReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentReconciliationScheduler.class);

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;

    public PaymentReconciliationScheduler(PaymentRepository paymentRepository,
                                        OrderRepository orderRepository,
                                        PaymentService paymentService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
    }

    @Scheduled(fixedDelay = 180000, initialDelay = 60000)
    public void reconcilePendingPaymentsAndExpireOrders() {
        Instant fiveMinutesAgo = Instant.now().minus(5, ChronoUnit.MINUTES);
        List<Payment> staleOnlinePayments = paymentRepository.findByStatusInAndCreatedAtBefore(
            List.of(PaymentStatus.INITIATED), fiveMinutesAgo
        ).stream()
         .filter(p -> p.getProvider() != PaymentProvider.COD)
         .toList();

        for (Payment payment : staleOnlinePayments) {
            try {
                paymentService.reconcilePayment(payment);
            } catch (Exception ex) {
                log.warn("Reconciliation skipped for payment {} (order {}): {}",
                        payment.getId(), payment.getOrder().getOrderNumber(), ex.getMessage());
            }
        }

        List<Order> expiredOrders = orderRepository.findByStatusAndExpiresAtBefore(
            OrderStatus.PAYMENT_PENDING, Instant.now()
        );
        for (Order order : expiredOrders) {
            order.setStatus(OrderStatus.EXPIRED);
            orderRepository.save(order);
            log.info("Expired unpaid checkout order {}", order.getOrderNumber());
        }
    }
}
