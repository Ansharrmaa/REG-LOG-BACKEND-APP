package com.auth.reglog.repository;

import com.auth.reglog.entity.SupportTicket;
import com.auth.reglog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    List<SupportTicket> findByUserOrderByCreatedAtDesc(User user);

    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    Optional<SupportTicket> findByTicketNumber(String ticketNumber);
}
