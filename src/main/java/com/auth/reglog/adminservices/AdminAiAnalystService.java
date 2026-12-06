package com.auth.reglog.adminservices;

import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse;
import com.auth.reglog.dto.response.AdminTimeSeriesReportResponse.TimeSeriesBucket;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.SupportTicket;
import com.auth.reglog.entity.TicketStatus;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.ProductRepository;
import com.auth.reglog.repository.SupportTicketRepository;
import com.auth.reglog.repository.UserRepository;
import com.auth.reglog.service.CouponService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Siya Admin BI Analyst: grounds executive questions against live DB revenue, conversion,
 * inventory health, customer counts, support tickets, and active promotions.
 */
@Service
public class AdminAiAnalystService {

    private static final Logger log = LoggerFactory.getLogger(AdminAiAnalystService.class);
    private static final String DEFAULT_ROUTER_URL = "https://router.huggingface.co/v1/chat/completions";

    private final AdminReportService adminReportService;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final String apiKey;
    private final String routerUrl;
    private final String modelId;
    private final int timeoutMs;

    @Autowired
    public AdminAiAnalystService(
            AdminReportService adminReportService,
            ProductRepository productRepository,
            UserRepository userRepository,
            SupportTicketRepository supportTicketRepository,
            CouponService couponService,
            ObjectMapper objectMapper,
            @Value("${app.rag.hf-token:}") String apiKey,
            @Value("${app.rag.router-url:" + DEFAULT_ROUTER_URL + "}") String routerUrl,
            @Value("${app.rag.model-id:Qwen/Qwen3.5-9B}") String modelId,
            @Value("${app.rag.timeout-ms:15000}") int timeoutMs
    ) {
        this(
                adminReportService,
                productRepository,
                userRepository,
                supportTicketRepository,
                couponService,
                objectMapper,
                apiKey,
                routerUrl,
                modelId,
                timeoutMs,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofMillis(Math.min(Math.max(3000, timeoutMs), 8000)))
                        .build()
        );
    }

    AdminAiAnalystService(
            AdminReportService adminReportService,
            ProductRepository productRepository,
            UserRepository userRepository,
            SupportTicketRepository supportTicketRepository,
            CouponService couponService,
            ObjectMapper objectMapper,
            String apiKey,
            String routerUrl,
            String modelId,
            int timeoutMs,
            HttpClient httpClient
    ) {
        this.adminReportService = adminReportService;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.couponService = couponService;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.routerUrl = (routerUrl != null && !routerUrl.isBlank()) ? routerUrl.trim() : DEFAULT_ROUTER_URL;
        this.modelId = (modelId != null && !modelId.isBlank()) ? modelId.trim() : "Qwen/Qwen3.5-9B";
        this.timeoutMs = Math.max(3000, timeoutMs);
        this.httpClient = httpClient;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> analyze(ChatRequest request) {
        String query = request != null && request.getMessage() != null ? request.getMessage().trim() : "";
        if (query.isBlank()) {
            query = "Summarize overall business performance, low stock alerts, and key next actions.";
        }

        AdminSnapshot snap = collectSnapshot();

        if (!apiKey.isBlank()) {
            String llmReply = callLlm(query, request != null ? request.getHistory() : List.of(), snap.contextText());
            if (llmReply != null && !llmReply.isBlank()) {
                return Map.of(
                        "reply", llmReply,
                        "mode", "live-ai-analyst",
                        "metrics", snap.summaryMap()
                );
            }
        }

        return Map.of(
                "reply", buildDeterministicAnalysis(query, snap),
                "mode", "local-bi-analyst",
                "metrics", snap.summaryMap()
        );
    }

    private AdminSnapshot collectSnapshot() {
        AdminTimeSeriesReportResponse daily = adminReportService.getTimeSeriesReport("daily");
        List<Product> products = productRepository.findByDeletedFalse();
        List<Product> outOfStock = products.stream().filter(p -> p.getStock() <= 0).toList();
        List<Product> lowStock = products.stream().filter(p -> p.getStock() > 0 && p.getStock() <= 5).toList();

        List<User> allUsers = userRepository.findAll();
        long adminCount = allUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count();
        long customerCount = allUsers.size() - adminCount;

        List<SupportTicket> tickets = supportTicketRepository.findAllByOrderByCreatedAtDesc();
        long openTickets = tickets.stream()
                .filter(t -> t.getStatus() == TicketStatus.OPEN || t.getStatus() == TicketStatus.IN_PROGRESS)
                .count();

        List<Map<String, Object>> coupons = couponService.listActiveCoupons();

        StringBuilder sb = new StringBuilder();
        sb.append("STORE ANALYTICS SNAPSHOT (LIVE DB):\n");
        sb.append(String.format(
                "- Total Revenue (14d window): INR %s | Avg Order Value: INR %s | Conversion Rate: %.1f%%\n",
                daily.getTotalRevenue(), daily.getAverageOrderValue(), daily.getConversionRatePct()
        ));
        sb.append(String.format(
                "- Orders: Total Attempted=%d, Success=%d, Pending=%d, Failed=%d, Cancelled=%d\n",
                daily.getTotalAttemptedOrders(), daily.getSuccessOrders(), daily.getPendingOrders(),
                daily.getFailedOrders(), daily.getCancelledOrders()
        ));
        if (daily.getPoints() != null && !daily.getPoints().isEmpty()) {
            sb.append("- Recent Daily Revenue Buckets:\n");
            int start = Math.max(0, daily.getPoints().size() - 5);
            for (int i = start; i < daily.getPoints().size(); i++) {
                TimeSeriesBucket b = daily.getPoints().get(i);
                sb.append(String.format("  * %s: INR %s (%d orders, %d items)\n",
                        b.getLabel(), b.getRevenue(), b.getOrderCount(), b.getItemsSold()));
            }
        }
        sb.append(String.format("- Catalog: Active Products=%d, Out of Stock=%d, Low Stock (<=5)=%d\n",
                products.size(), outOfStock.size(), lowStock.size()));
        if (!outOfStock.isEmpty()) {
            sb.append("  * Out of Stock Items: ")
              .append(String.join(", ", outOfStock.stream().limit(8).map(Product::getName).toList()))
              .append("\n");
        }
        if (!lowStock.isEmpty()) {
            sb.append("  * Low Stock Items: ")
              .append(String.join(", ", lowStock.stream().limit(8).map(p -> p.getName() + " (" + p.getStock() + " left)").toList()))
              .append("\n");
        }
        sb.append(String.format("- Users: Total=%d (Customers=%d, Admins=%d)\n", allUsers.size(), customerCount, adminCount));
        sb.append(String.format("- Support Tickets: Total=%d, Open/In-Progress=%d\n", tickets.size(), openTickets));
        if (!tickets.isEmpty()) {
            sb.append("  * Latest Tickets: ")
              .append(String.join("; ", tickets.stream().limit(4).map(t -> t.getTicketNumber() + " [" + t.getStatus() + "] " + t.getSubject()).toList()))
              .append("\n");
        }
        sb.append("- Active Coupons: ");
        if (coupons.isEmpty()) {
            sb.append("None\n");
        } else {
            sb.append(String.join(", ", coupons.stream().map(c -> c.get("code") + " (" + c.get("description") + ")").toList()))
              .append("\n");
        }

        Map<String, Object> cohorts = adminReportService.getCohortAndAbandonmentAnalytics();
        sb.append(String.format(
                "- Cohorts & Abandoned Carts: Active Cart Users=%s, Cart Value=INR %s, Checkout Drop-offs=%s, Repeat Buyers=%s/%s (%s%%), Top Customer LTV=INR %s\n",
                cohorts.get("activeCartUsers"),
                cohorts.get("activeCartValue"),
                cohorts.get("checkoutDropOffOrders"),
                cohorts.get("repeatBuyersCount"),
                cohorts.get("uniqueBuyersCount"),
                cohorts.get("repeatBuyerRatePct"),
                cohorts.get("topCustomerLtv")
        ));

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("revenue", daily.getTotalRevenue());
        summary.put("aov", daily.getAverageOrderValue());
        summary.put("conversionRatePct", daily.getConversionRatePct());
        summary.put("successOrders", daily.getSuccessOrders());
        summary.put("failedOrders", daily.getFailedOrders());
        summary.put("outOfStockCount", outOfStock.size());
        summary.put("lowStockCount", lowStock.size());
        summary.put("openTickets", openTickets);
        summary.put("totalUsers", allUsers.size());
        summary.put("adminCount", adminCount);

        return new AdminSnapshot(sb.toString(), summary, daily, outOfStock, lowStock, openTickets, allUsers.size(), adminCount);
    }

    private String callLlm(String query, List<ChatRequest.ChatTurn> history, String contextText) {
        try {
            String systemPrompt =
                    "You are Siya Admin Analyst, an executive e-commerce business intelligence assistant for Siya Vastra.\n"
                    + "RULES:\n"
                    + "1. Answer ONLY using the LIVE DB SNAPSHOT below. Never invent numbers or product names.\n"
                    + "2. Present currency in INR (₹) and give crisp, actionable recommendations.\n"
                    + "3. Keep answers clear, structured, and concise (under 180 words).\n\n"
                    + contextText;

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));
            if (history != null) {
                int start = Math.max(0, history.size() - 4);
                for (int i = start; i < history.size(); i++) {
                    ChatRequest.ChatTurn t = history.get(i);
                    if (t != null && ("user".equals(t.getRole()) || "assistant".equals(t.getRole()))
                            && t.getContent() != null && !t.getContent().isBlank()) {
                        messages.add(Map.of("role", t.getRole(), "content", t.getContent().trim()));
                    }
                }
            }
            messages.add(Map.of("role", "user", "content", query));

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", modelId);
            payload.put("messages", messages);
            payload.put("max_tokens", 340);
            payload.put("temperature", 0.2);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(routerUrl))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.warn("Admin AI Analyst router returned HTTP {}", resp.statusCode());
                return null;
            }
            JsonNode root = objectMapper.readTree(resp.body());
            return root.path("choices").path(0).path("message").path("content").asText("").trim();
        } catch (Exception ex) {
            log.warn("Admin AI Analyst router fallback triggered: {}", ex.getMessage());
            return null;
        }
    }

    private String buildDeterministicAnalysis(String query, AdminSnapshot snap) {
        String lower = query.toLowerCase(Locale.ROOT);
        if (lower.contains("stock") || lower.contains("inventory")) {
            return String.format(
                    "Inventory Summary: %d out-of-stock item(s) and %d low-stock item(s) (<=5 units).%s",
                    snap.outOfStock.size(),
                    snap.lowStock.size(),
                    snap.lowStock.isEmpty() ? "" : " Priority restock: " + String.join(", ", snap.lowStock.stream().limit(5).map(p -> p.getName() + " (" + p.getStock() + ")").toList())
            );
        }
        if (lower.contains("ticket") || lower.contains("support") || lower.contains("user") || lower.contains("admin")) {
            return String.format(
                    "Team & Support Snapshot: %d total accounts (%d admins), and %d open/in-progress concierge ticket(s) needing attention.",
                    snap.totalUsers, snap.adminCount, snap.openTickets
            );
        }
        return String.format(
                "Executive Summary: Revenue ₹%s across %d successful order(s) (AOV ₹%s, Conversion %.1f%%, Failed %d). Inventory: %d out of stock, %d low stock. Support: %d open ticket(s).",
                snap.daily.getTotalRevenue(), snap.daily.getSuccessOrders(), snap.daily.getAverageOrderValue(),
                snap.daily.getConversionRatePct(), snap.daily.getFailedOrders(),
                snap.outOfStock.size(), snap.lowStock.size(), snap.openTickets
        );
    }

    private record AdminSnapshot(
            String contextText,
            Map<String, Object> summaryMap,
            AdminTimeSeriesReportResponse daily,
            List<Product> outOfStock,
            List<Product> lowStock,
            long openTickets,
            long totalUsers,
            long adminCount
    ) {}
}
