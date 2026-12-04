package com.auth.reglog.controller;

import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.dto.response.ChatResponse;
import com.auth.reglog.entity.User;
import com.auth.reglog.service.RagChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@Tag(name = "AI Concierge", description = "RAG-grounded Atelier chatbot powered by Hugging Face Spaces & live catalog DB")
public class ChatController {

    private final RagChatService ragChatService;

    public ChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @GetMapping("/status")
    @Operation(summary = "AI Concierge status")
    public ResponseEntity<ApiResponse> status() {
        boolean spaceReady = ragChatService.isSpaceConfigured();
        boolean routerReady = ragChatService.isHfRouterConfigured();
        String mode = spaceReady ? "hf-rag-space" : (routerReady ? "hf-router-rag" : "local-db-rag");
        return ResponseEntity.ok(ApiResponse.of("Atelier AI status retrieved", Map.of(
                "ready", true,
                "spaceConfigured", spaceReady,
                "hfRouterConfigured", routerReady,
                "mode", mode
        )));
    }

    @PostMapping
    @Operation(summary = "Ask the Siya Vastra Atelier AI Concierge")
    public ResponseEntity<ApiResponse> ask(
            @Valid @RequestBody ChatRequest payload,
            HttpServletRequest request
    ) {
        Object userObj = request.getAttribute("currentUser");
        User currentUser = userObj instanceof User u ? u : null;
        ChatResponse reply = ragChatService.ask(payload, currentUser);
        return ResponseEntity.ok(ApiResponse.of("Concierge reply generated", reply));
    }
}
