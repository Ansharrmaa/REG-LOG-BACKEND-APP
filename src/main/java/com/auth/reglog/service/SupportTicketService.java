package com.auth.reglog.service;

import com.auth.reglog.dto.request.AdminTicketReplyRequest;
import com.auth.reglog.dto.request.SupportTicketRequest;
import com.auth.reglog.dto.response.SupportTicketResponse;
import com.auth.reglog.entity.SupportTicket;
import com.auth.reglog.entity.TicketStatus;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.SupportTicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SupportTicketService {

    private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SupportTicketRepository ticketRepository;
    private final EmailService emailService;

    public SupportTicketService(SupportTicketRepository ticketRepository, EmailService emailService) {
        this.ticketRepository = ticketRepository;
        this.emailService = emailService;
    }

    @Transactional
    public SupportTicketResponse createTicket(User user, SupportTicketRequest req) {
        SupportTicket ticket = new SupportTicket();
        ticket.setTicketNumber(generateTicketNumber());
        ticket.setUser(user);
        ticket.setCustomerName(user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName()
                : user.getUsername());
        ticket.setCustomerEmail(user.getEmail());
        ticket.setOrderNumber(req.getOrderNumber() != null && !req.getOrderNumber().isBlank()
                ? req.getOrderNumber().trim().toUpperCase()
                : null);
        ticket.setCategory(req.getCategory() != null && !req.getCategory().isBlank()
                ? req.getCategory().trim().toUpperCase()
                : "GENERAL");
        ticket.setSubject(req.getSubject().trim());
        ticket.setMessage(req.getMessage().trim());
        ticket.setStatus(TicketStatus.OPEN);

        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<SupportTicketResponse> getTicketsForUser(User user) {
        return ticketRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SupportTicketResponse> getAllTicketsForAdmin() {
        return ticketRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SupportTicketResponse replyToTicket(User admin, String ticketNumber, AdminTicketReplyRequest req) {
        SupportTicket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Support ticket not found: " + ticketNumber));

        ticket.setStatus(req.getStatus());
        if (req.getReplyNote() != null && !req.getReplyNote().isBlank()) {
            ticket.setAdminReply(req.getReplyNote().trim());
        }
        ticket.setRepliedBy(admin.getUsername());
        ticket.setRepliedAt(Instant.now());

        SupportTicket saved = ticketRepository.save(ticket);
        emailService.sendSupportTicketReplyEmail(saved);
        return toResponse(saved);
    }

    private String generateTicketNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        }
        return "TCK-" + datePart + "-" + code;
    }

    private SupportTicketResponse toResponse(SupportTicket t) {
        SupportTicketResponse dto = new SupportTicketResponse();
        dto.setId(t.getId());
        dto.setTicketNumber(t.getTicketNumber());
        dto.setCustomerName(t.getCustomerName());
        dto.setCustomerEmail(t.getCustomerEmail());
        dto.setOrderNumber(t.getOrderNumber());
        dto.setCategory(t.getCategory());
        dto.setSubject(t.getSubject());
        dto.setMessage(t.getMessage());
        dto.setStatus(t.getStatus());
        dto.setAdminReply(t.getAdminReply());
        dto.setRepliedBy(t.getRepliedBy());
        dto.setRepliedAt(t.getRepliedAt());
        dto.setCreatedAt(t.getCreatedAt());
        dto.setUpdatedAt(t.getUpdatedAt());
        return dto;
    }
}
