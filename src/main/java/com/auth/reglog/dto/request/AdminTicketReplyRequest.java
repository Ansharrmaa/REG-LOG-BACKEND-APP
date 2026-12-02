package com.auth.reglog.dto.request;

import com.auth.reglog.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AdminTicketReplyRequest {

    @Size(max = 2000, message = "Reply note cannot exceed 2000 characters")
    private String replyNote;

    @NotNull(message = "Ticket status is required")
    private TicketStatus status;

    public String getReplyNote() { return replyNote; }
    public void setReplyNote(String replyNote) { this.replyNote = replyNote; }
    public TicketStatus getStatus() { return status; }
    public void setStatus(TicketStatus status) { this.status = status; }
}
