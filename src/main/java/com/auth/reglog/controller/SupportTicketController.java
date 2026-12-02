package com.auth.reglog.controller;

import com.auth.reglog.dto.request.SupportTicketRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.SupportTicketResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.service.SupportTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/support")
@Tag(name = "Customer Concierge Support", description = "Submit and track customer support tickets")
public class SupportTicketController {

    private final SupportTicketService supportTicketService;

    public SupportTicketController(SupportTicketService supportTicketService) {
        this.supportTicketService = supportTicketService;
    }

    @GetMapping("/tickets")
    @Operation(summary = "List my support tickets")
    public ResponseEntity<ApiResponse> getMyTickets(HttpServletRequest request) {
        User user = getAuthenticatedUser(request);
        List<SupportTicketResponse> tickets = supportTicketService.getTicketsForUser(user);
        return ResponseEntity.ok(ApiResponse.of("Support tickets retrieved", tickets));
    }

    @PostMapping("/tickets")
    @Operation(summary = "Create a customer support ticket")
    public ResponseEntity<ApiResponse> createTicket(
            @Valid @RequestBody SupportTicketRequest payload,
            HttpServletRequest request
    ) {
        User user = getAuthenticatedUser(request);
        SupportTicketResponse created = supportTicketService.createTicket(user, payload);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of("Concierge ticket submitted", created));
    }

    private User getAuthenticatedUser(HttpServletRequest request) {
        User user = (User) request.getAttribute("authenticatedUser");
        if (user == null) {
            user = (User) request.getAttribute("currentUser");
        }
        if (user == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return user;
    }
}
