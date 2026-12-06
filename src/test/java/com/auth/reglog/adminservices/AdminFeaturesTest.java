package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.request.CreateAdminRequest;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse;
import com.auth.reglog.dto.response.AdminUserResponse;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.SupportTicketRepository;
import com.auth.reglog.repository.UserRepository;
import com.auth.reglog.service.CouponService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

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
class AdminFeaturesTest {

    @Mock private UserRepository userRepository;
    @Mock private AdminReportService adminReportService;
    @Mock private ProductRepository productRepository;
    @Mock private SupportTicketRepository supportTicketRepository;
    @Mock private CouponService couponService;
    @Mock private HttpClient httpClient;

    @Test
    void createsNewAdminAccountWithEncodedPasswordAndAdminRole() {
        AdminUserService service = new AdminUserService(userRepository, new BCryptPasswordEncoder());
        CreateAdminRequest req = new CreateAdminRequest();
        req.setUsername("ops_admin");
        req.setEmail("ops@siyavastra.com");
        req.setFullName("Operations Lead");
        req.setPassword("StrongPass@2026");

        when(userRepository.existsByUsername("ops_admin")).thenReturn(false);
        when(userRepository.existsByEmail("ops@siyavastra.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(99L);
            return u;
        });

        AdminUserResponse res = service.createAdmin(req);
        assertThat(res.getId()).isEqualTo(99L);
        assertThat(res.getRole()).isEqualTo(Role.ADMIN);
        assertThat(res.getEmail()).isEqualTo("ops@siyavastra.com");
    }

    @Test
    @SuppressWarnings("unchecked")
    void adminAiAnalystQueriesLiveSnapshotViaRouter() throws Exception {
        AdminTimeSeriesReportResponse report = new AdminTimeSeriesReportResponse();
        report.setTotalRevenue(new BigDecimal("125000.00"));
        report.setAverageOrderValue(new BigDecimal("25000.00"));
        report.setSuccessOrders(5);
        report.setFailedOrders(1);
        report.setCancelledOrders(0);
        report.setPendingOrders(0);
        report.setTotalAttemptedOrders(6);
        report.setConversionRatePct(83.3);
        report.setPoints(List.of());

        Product low = new Product();
        low.setId(4L);
        low.setName("Banarasi Gold Zari Saree");
        low.setStock(2);

        when(adminReportService.getTimeSeriesReport("daily")).thenReturn(report);
        when(productRepository.findByDeletedFalse()).thenReturn(List.of(low));
        when(userRepository.findAll()).thenReturn(List.of());
        when(supportTicketRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(couponService.listActiveCoupons()).thenReturn(List.of());

        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"Revenue is ₹1,25,000 across 5 orders; restock Banarasi Gold Zari Saree (2 left).\"}}]}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        AdminAiAnalystService analyst = new AdminAiAnalystService(
                adminReportService,
                productRepository,
                userRepository,
                supportTicketRepository,
                couponService,
                new ObjectMapper(),
                "test-key",
                "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
                "gemini-3.5-flash-lite",
                10000,
                httpClient
        );

        ChatRequest req = new ChatRequest();
        req.setMessage("Analyze revenue and low stock");
        Map<String, Object> out = analyst.analyze(req);

        assertThat(out.get("mode")).isEqualTo("live-ai-analyst");
        assertThat(String.valueOf(out.get("reply"))).contains("₹1,25,000");
        verify(httpClient).send(any(HttpRequest.class), any());
    }
}
