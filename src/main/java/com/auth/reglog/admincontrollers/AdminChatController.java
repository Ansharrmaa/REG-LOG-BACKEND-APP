package com.auth.reglog.admincontrollers;

import com.auth.reglog.adminservices.AdminAiAnalystService;
import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.service.RagChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/chat")
public class AdminChatController {

    private final RagChatService ragChatService;
    private final AdminAiAnalystService adminAiAnalystService;

    public AdminChatController(RagChatService ragChatService, AdminAiAnalystService adminAiAnalystService) {
        this.ragChatService = ragChatService;
        this.adminAiAnalystService = adminAiAnalystService;
    }

    @PostMapping("/sync")
    public ResponseEntity<ApiResponse> syncCatalogToRagSpace() {
        boolean configured = ragChatService.isSpaceConfigured();
        int totalChunks = configured ? ragChatService.syncCatalogToSpace() : 0;
        String msg = configured
                ? "Catalog synced to Hugging Face RAG Space (" + totalChunks + " vectors)"
                : "RAG_SPACE_URL is not configured yet; local DB retriever remains active";
        return ResponseEntity.ok(ApiResponse.of(msg, Map.of(
                "spaceConfigured", configured,
                "totalChunks", totalChunks
        )));
    }

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse> askAdminAnalyst(@Valid @RequestBody ChatRequest request) {
        Map<String, Object> result = adminAiAnalystService.analyze(request);
        return ResponseEntity.ok(ApiResponse.of("Admin analytics reply generated", result));
    }
}
