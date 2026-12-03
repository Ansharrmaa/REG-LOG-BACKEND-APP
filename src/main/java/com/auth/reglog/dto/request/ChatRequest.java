package com.auth.reglog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ChatRequest {

    @NotBlank(message = "Please enter a question for the Atelier Concierge")
    @Size(max = 1000, message = "Message cannot exceed 1000 characters")
    private String message;

    private List<ChatTurn> history;

    public static class ChatTurn {
        private String role;
        private String content;

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<ChatTurn> getHistory() { return history; }
    public void setHistory(List<ChatTurn> history) { this.history = history; }
}
