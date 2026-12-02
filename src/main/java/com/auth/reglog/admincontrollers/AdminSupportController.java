package com.auth.reglog.admincontrollers;

import com.auth.reglog.dto.request.AdminTicketReplyRequest;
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
@RequestMapping("/admin/support")
@Tag(name = "Admin Support", description = "Customer Concierge & Support Tickets management for ADMIN")
public class AdminSupportController {

    private final SupportTicketService supportTicketService;

    public AdminSupportController(SupportTicketService supportTicketService) {
        this.supportTicketService = supportTicketService;
    }

    @GetMapping("/tickets")
    @Operation(summary = "List all customer support tickets")
    public ResponseEntity<ApiResponse> listAllTickets() {
        List<SupportTicketResponse> tickets = supportTicketService.getAllTicketsForAdmin();
        return ResponseEntity.ok(ApiResponse.of("All support tickets retrieved", tickets));
    }

    @PutMapping("/tickets/{ticketNumber}/reply")
    @Operation(summary = "Send concierge reply & update ticket status")
    public ResponseEntity<ApiResponse> replyToTicket(
            @PathVariable("ticketNumber") String ticketNumber,
            @Valid @RequestBody AdminTicketReplyRequest payload,
            HttpServletRequest request
    ) {
        User admin = (User) request.getAttribute("authenticatedUser");
        if (admin == null) {
            admin = (User) request.getAttribute("currentUser");
        }
        if (admin == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Admin authentication required");
        }
        SupportTicketResponse updated = supportTicketService.replyToTicket(admin, ticketNumber, payload);
        return ResponseEntity.ok(ApiResponse.of("Concierge reply sent for " + updated.getTicketNumber(), updated));
    }
}
