package com.auth.reglog.service;

import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.response.ChatResponse;
import com.auth.reglog.entity.Category;
import com.auth.reglog.entity.Product;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagChatServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private CouponService couponService;
    @Mock private HttpClient httpClient;

    private RagChatService ragChatService;

    @BeforeEach
    void setUp() {
        ragChatService = new RagChatService(
                productRepository,
                orderRepository,
                couponService,
                new ObjectMapper(),
                "",
                "",
                "hf_test_router_token",
                "Qwen/Qwen2.5-7B-Instruct",
                10000,
                httpClient
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesHfRouterRagWithCatalogProductsAndGuidesWhenTokenConfigured() throws Exception {
        Category cat = new Category();
        cat.setName("Heritage Sarees");
        Product saree = new Product();
        saree.setId(2L);
        saree.setName("Kanjeevaram Temple Silk Saree");
        saree.setDescription("Handwoven pure mulberry silk for bridal trousseau.");
        saree.setPrice(new BigDecimal("22999.00"));
        saree.setStock(5);
        saree.setAudience("WOMEN");
        saree.setOccasion("Bridal");
        saree.setCategory(cat);

        when(couponService.listActiveCoupons()).thenReturn(List.of(Map.of("code", "SILK10", "description", "10% off")));
        when(productRepository.findByDeletedFalse()).thenReturn(List.of(saree));

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"We recommend our Kanjeevaram Temple Silk Saree at ₹22,999.\"}}]}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ChatRequest req = new ChatRequest();
        req.setMessage("Suggest bridal silk sarees under 30000");
        ChatResponse reply = ragChatService.ask(req, null);

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertThat(captor.getValue().uri().toString()).isEqualTo("https://router.huggingface.co/v1/chat/completions");
        assertThat(captor.getValue().headers().firstValue("Authorization")).contains("Bearer hf_test_router_token");
        assertThat(reply.getMode()).isEqualTo("hf-router-rag");
        assertThat(reply.getReply()).contains("Kanjeevaram Temple Silk Saree");
        assertThat(reply.getProducts()).hasSize(1);
        assertThat(reply.getSources()).contains("catalog-db");
    }

    @Test
    @SuppressWarnings("unchecked")
    void fallsBackToLocalDbRagWhenHfRouterReturns403() throws Exception {
        when(couponService.listActiveCoupons()).thenReturn(List.of());
        when(productRepository.findByDeletedFalse()).thenReturn(List.of());

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(403);
        when(response.body()).thenReturn("{\"error\":\"Insufficient permissions\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ChatRequest req = new ChatRequest();
        req.setMessage("What is your shipping policy?");
        ChatResponse reply = ragChatService.ask(req, null);

        assertThat(reply.getMode()).isEqualTo("local-db-rag");
        assertThat(reply.getReply()).contains("white-glove insured pan-India shipping");
        assertThat(reply.getSources()).contains("shipping-and-returns");
    }

    @Test
    @SuppressWarnings("unchecked")
    void supportsCustomOpenAiCompatibleRouterUrlAndModelId() throws Exception {
        RagChatService customRouterService = new RagChatService(
                productRepository,
                orderRepository,
                couponService,
                new ObjectMapper(),
                "",
                "",
                "test-gemini-or-groq-key",
                "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
                "gemini-2.5-flash",
                10000,
                httpClient
        );

        when(couponService.listActiveCoupons()).thenReturn(List.of());
        when(productRepository.findByDeletedFalse()).thenReturn(List.of());

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"Dry clean only and store wrapped in muslin cloth.\"}}]}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ChatRequest req = new ChatRequest();
        req.setMessage("How do I care for Banarasi silk?");
        ChatResponse reply = customRouterService.ask(req, null);

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(captor.capture(), any());
        assertThat(captor.getValue().uri().toString()).isEqualTo("https://generativelanguage.googleapis.com/v1beta/openai/chat/completions");
        assertThat(reply.getMode()).isEqualTo("hf-router-rag");
        assertThat(reply.getReply()).contains("muslin cloth");
        assertThat(reply.getSources()).contains("silk-care-guide");
    }
}
