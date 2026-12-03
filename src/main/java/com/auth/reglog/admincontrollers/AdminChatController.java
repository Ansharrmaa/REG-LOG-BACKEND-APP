package com.auth.reglog.admincontrollers;

import com.auth.reglog.dto.response.ApiResponse;
import com.auth.reglog.service.RagChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/chat")
public class AdminChatController {

    private final RagChatService ragChatService;

    public AdminChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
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
}
