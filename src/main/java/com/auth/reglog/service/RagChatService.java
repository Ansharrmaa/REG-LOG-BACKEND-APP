package com.auth.reglog.service;

import com.auth.reglog.dto.request.ChatRequest;
import com.auth.reglog.dto.response.ChatResponse;
import com.auth.reglog.dto.response.ChatResponse.RecommendedProduct;
import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.ProductImage;
import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.repository.OrderRepository;
import com.auth.reglog.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Orchestrates Siya Vastra's Atelier AI RAG Chatbot:
 * - Proxies grounded queries + live catalog/session context to an external Hugging Face Docker Space.
 * - Falls back to direct Hugging Face Inference Providers (router.huggingface.co) grounded on live TiDB catalog
 *   + Atelier markdown knowledge guides when HF_TOKEN is configured.
 * - Falls back seamlessly to a deterministic SQL-backed RAG retriever offline or if inference providers fail.
 */
@Service
public class RagChatService {

    private static final Logger log = LoggerFactory.getLogger(RagChatService.class);
    private static final String DEFAULT_ROUTER_CHAT_URL = "https://router.huggingface.co/v1/chat/completions";
    private static final Pattern PRICE_CEILING_PATTERN =
            Pattern.compile("(?:under|below|less than|max|within|upto|up to)\\s*(?:₹|inr|rs\\.?|\\$)?\\s*(\\d+(?:,\\d+)*(?:\\.\\d+)?)\\s*(k)?", Pattern.CASE_INSENSITIVE);

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final Map<String, String> knowledgeGuides;

    private String spaceUrl;
    private String apiSecret;
    private String hfToken;
    private String routerUrl;
    private String modelId;
    private int timeoutMs;

    @Autowired
    public RagChatService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            CouponService couponService,
            ObjectMapper objectMapper,
            @Value("${app.rag.space-url:}") String spaceUrl,
            @Value("${app.rag.api-secret:}") String apiSecret,
            @Value("${app.rag.hf-token:}") String hfToken,
            @Value("${app.rag.router-url:" + DEFAULT_ROUTER_CHAT_URL + "}") String routerUrl,
            @Value("${app.rag.model-id:Qwen/Qwen3.5-9B}") String modelId,
            @Value("${app.rag.timeout-ms:15000}") int timeoutMs
    ) {
        this(
                productRepository,
                orderRepository,
                couponService,
                objectMapper,
                spaceUrl,
                apiSecret,
                hfToken,
                routerUrl,
                modelId,
                timeoutMs,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofMillis(Math.min(Math.max(3000, timeoutMs), 8000)))
                        .build()
        );
    }

    RagChatService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            CouponService couponService,
            ObjectMapper objectMapper,
            String spaceUrl,
            String apiSecret,
            String hfToken,
            String modelId,
            int timeoutMs,
            HttpClient httpClient
    ) {
        this(
                productRepository,
                orderRepository,
                couponService,
                objectMapper,
                spaceUrl,
                apiSecret,
                hfToken,
                DEFAULT_ROUTER_CHAT_URL,
                modelId,
                timeoutMs,
                httpClient
        );
    }

    RagChatService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            CouponService couponService,
            ObjectMapper objectMapper,
            String spaceUrl,
            String apiSecret,
            String hfToken,
            String routerUrl,
            String modelId,
            int timeoutMs,
            HttpClient httpClient
    ) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.couponService = couponService;
        this.objectMapper = objectMapper;
        this.spaceUrl = normalizeUrl(spaceUrl);
        this.apiSecret = apiSecret != null ? apiSecret.trim() : "";
        this.hfToken = hfToken != null ? hfToken.trim() : "";
        this.routerUrl = (routerUrl != null && !routerUrl.isBlank()) ? routerUrl.trim() : DEFAULT_ROUTER_CHAT_URL;
        this.modelId = (modelId != null && !modelId.isBlank()) ? modelId.trim() : "Qwen/Qwen3.5-9B";
        this.timeoutMs = Math.max(3000, timeoutMs);
        this.httpClient = httpClient;
        this.knowledgeGuides = loadKnowledgeGuides();
    }

    private String normalizeUrl(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("/+$", "");
    }

    public boolean isSpaceConfigured() {
        return spaceUrl != null && !spaceUrl.isBlank();
    }

    public boolean isHfRouterConfigured() {
        return hfToken != null && !hfToken.isBlank();
    }

    /** Exposed for integration tests targeting a local mock HTTP server. */
    public void setSpaceConfigForTest(String spaceUrl, String apiSecret) {
        this.spaceUrl = normalizeUrl(spaceUrl);
        this.apiSecret = apiSecret != null ? apiSecret.trim() : "";
    }

    public void setRouterConfigForTest(String hfToken, String modelId) {
        this.hfToken = hfToken != null ? hfToken.trim() : "";
        if (modelId != null && !modelId.isBlank()) {
            this.modelId = modelId.trim();
        }
    }

    @Transactional(readOnly = true)
    public ChatResponse ask(ChatRequest req, User currentUser) {
        String query = req.getMessage() != null ? req.getMessage().trim() : "";
        String userContext = buildSessionContext(currentUser);

        if (isSpaceConfigured()) {
            ChatResponse remote = callHuggingFaceSpaceAsk(query, req.getHistory(), userContext);
            if (remote != null) {
                return remote;
            }
        }
        if (isHfRouterConfigured()) {
            ChatResponse routerReply = callHuggingFaceRouterAsk(query, req.getHistory(), userContext, currentUser);
            if (routerReply != null) {
                return routerReply;
            }
        }
        return answerLocallyFromDatabase(query, currentUser);
    }

    private String buildSessionContext(User currentUser) {
        StringBuilder sb = new StringBuilder();
        try {
            List<Map<String, Object>> coupons = couponService.listActiveCoupons();
            if (!coupons.isEmpty()) {
                sb.append("Active Promo Coupons: ");
                for (Map<String, Object> c : coupons) {
                    sb.append(c.get("code"))
                      .append(" (")
                      .append(c.get("description"))
                      .append("); ");
                }
                sb.append("\n");
            }
        } catch (Exception ignored) {
        }

        if (currentUser != null && currentUser.getRole() == Role.CUSTOMER) {
            try {
                List<Order> recentOrders = orderRepository.findByUserOrderByCreatedAtDesc(currentUser);
                if (!recentOrders.isEmpty()) {
                    sb.append("Signed-in Patron: ").append(currentUser.getUsername()).append("\n");
                    int count = Math.min(2, recentOrders.size());
                    for (int i = 0; i < count; i++) {
                        Order o = recentOrders.get(i);
                        sb.append("Recent Order #").append(o.getOrderNumber())
                          .append(" | Payment: ").append(o.getStatus())
                          .append(" | Fulfillment: ").append(o.getFulfillmentStatus())
                          .append(" | Total: INR ").append(o.getTotalAmount())
                          .append("\n");
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return sb.toString().trim();
    }

    private ChatResponse callHuggingFaceSpaceAsk(String query, List<ChatRequest.ChatTurn> history, String userContext) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", query);
            body.put("history", history != null ? history : List.of());
            body.put("userContext", userContext);

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(spaceUrl + "/ask"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
            if (!apiSecret.isBlank()) {
                builder.header("X-RAG-Secret", apiSecret);
            }

            HttpResponse<String> resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.warn("HF RAG Space /ask returned HTTP {}: {}", resp.statusCode(), resp.body());
                return null;
            }

            JsonNode root = objectMapper.readTree(resp.body());
            ChatResponse out = new ChatResponse();
            out.setReply(root.path("reply").asText(""));
            out.setMode(root.path("mode").asText("hf-rag-space"));

            List<RecommendedProduct> recs = new ArrayList<>();
            if (root.has("products") && root.get("products").isArray()) {
                for (JsonNode p : root.get("products")) {
                    RecommendedProduct rp = new RecommendedProduct();
                    if (p.hasNonNull("id")) rp.setId(p.get("id").asLong());
                    rp.setName(p.path("name").asText(""));
                    if (p.has("price") && !p.get("price").isNull()) {
                        rp.setPrice(new BigDecimal(p.get("price").asText("0")));
                    }
                    rp.setStock(p.path("stock").asInt(0));
                    rp.setCategoryName(p.path("categoryName").asText(""));
                    rp.setAudience(p.path("audience").asText("WOMEN"));
                    rp.setOccasion(p.path("occasion").asText(null));
                    rp.setImageUrl(p.path("imageUrl").asText(""));
                    rp.setUrl(p.path("url").asText(rp.getId() != null ? "/products/" + rp.getId() : "/customerhome"));
                    recs.add(rp);
                }
            }
            out.setProducts(recs);

            List<String> sources = new ArrayList<>();
            if (root.has("sources") && root.get("sources").isArray()) {
                for (JsonNode s : root.get("sources")) {
                    sources.add(s.asText());
                }
            }
            out.setSources(sources);
            return out;
        } catch (Exception ex) {
            log.warn("HF RAG Space unavailable ({}). Falling back cleanly to local DB retriever.", ex.getMessage());
            return null;
        }
    }

    private ChatResponse callHuggingFaceRouterAsk(
            String query,
            List<ChatRequest.ChatTurn> history,
            String userContext,
            User currentUser
    ) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> sources = new ArrayList<>();
            List<RecommendedProduct> matchedProducts = findMatchingProducts(query, lower);
            if (!matchedProducts.isEmpty()) {
                sources.add("catalog-db");
            }

            List<Map.Entry<String, String>> guides = retrieveRelevantGuides(lower);
            for (Map.Entry<String, String> g : guides) {
                sources.add(g.getKey());
            }

            StringBuilder contextBlock = new StringBuilder();
            for (RecommendedProduct rp : matchedProducts) {
                contextBlock.append(String.format(
                        "- Creation #%d: %s | Category: %s | Wardrobe: %s | Occasion: %s | Price: INR %s | Stock: %d | URL: %s%n",
                        rp.getId(),
                        rp.getName(),
                        rp.getCategoryName(),
                        rp.getAudience(),
                        rp.getOccasion() != null ? rp.getOccasion() : "All Occasions",
                        rp.getPrice(),
                        rp.getStock(),
                        rp.getUrl()
                ));
            }
            for (Map.Entry<String, String> g : guides) {
                contextBlock.append("\n[Siya Vastra Guide: ").append(g.getKey()).append("]\n")
                        .append(g.getValue()).append("\n");
            }
            if (currentUser != null && currentUser.getRole() == Role.CUSTOMER && (lower.contains("order") || lower.contains("track"))) {
                sources.add("orders-db");
            }

            String systemPrompt =
                    "You are Siya, the Royal Atelier AI Stylist & Concierge for Siya Vastra, a luxury Indian ethnic couture house.\n"
                    + "STRICT GROUNDING RULES:\n"
                    + "1. Answer ONLY using the RETRIEVED CONTEXT and PATRON SESSION CONTEXT provided below.\n"
                    + "2. NEVER fabricate prices, discount codes, stock counts, fabrics, delivery guarantees, or product IDs.\n"
                    + "3. Express all currency values cleanly in INR (₹) matching exact retrieved numbers.\n"
                    + "4. If information is missing from context, apologize gracefully and direct the patron to Concierge Support (/support).\n"
                    + "5. Keep answers warm, refined, and concise (under 140 words).\n\n"
                    + "RETRIEVED CONTEXT:\n"
                    + (contextBlock.isEmpty() ? "No specific catalog records matched; guide patron politely." : contextBlock.toString());

            if (userContext != null && !userContext.isBlank()) {
                systemPrompt += "\n\nPATRON SESSION CONTEXT (Current Signed-In User Only):\n" + userContext;
            }

            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", systemPrompt));
            if (history != null) {
                int start = Math.max(0, history.size() - 4);
                for (int i = start; i < history.size(); i++) {
                    ChatRequest.ChatTurn turn = history.get(i);
                    if (turn != null && ("user".equals(turn.getRole()) || "assistant".equals(turn.getRole()))
                            && turn.getContent() != null && !turn.getContent().isBlank()) {
                        messages.add(Map.of("role", turn.getRole(), "content", turn.getContent().trim()));
                    }
                }
            }
            messages.add(Map.of("role", "user", "content", query));

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", modelId);
            body.put("messages", messages);
            body.put("max_tokens", 280);
            body.put("temperature", 0.2);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(routerUrl))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + hfToken)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.warn("HF Router returned HTTP {}: {}", resp.statusCode(), resp.body());
                return null;
            }

            JsonNode root = objectMapper.readTree(resp.body());
            String reply = root.path("choices").path(0).path("message").path("content").asText("").trim();
            if (reply.isBlank()) {
                return null;
            }

            ChatResponse out = new ChatResponse();
            out.setReply(reply);
            out.setProducts(matchedProducts);
            out.setSources(sources);
            out.setMode("hf-router-rag");
            return out;
        } catch (Exception ex) {
            log.warn("HF Router unavailable ({}). Falling back to local DB retriever.", ex.getMessage());
            return null;
        }
    }

    private List<Map.Entry<String, String>> retrieveRelevantGuides(String lower) {
        if (knowledgeGuides.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<String, String>> matched = new ArrayList<>();
        if (lower.contains("ship") || lower.contains("delivery") || lower.contains("return") || lower.contains("refund")) {
            addGuideIfPresent("shipping-and-returns", matched);
        }
        if (lower.contains("care") || lower.contains("wash") || lower.contains("clean") || lower.contains("zari") || lower.contains("store")) {
            addGuideIfPresent("silk-care-guide", matched);
        }
        if (lower.contains("tailor") || lower.contains("blouse") || lower.contains("pico") || lower.contains("size") || lower.contains("fit") || lower.contains("alter") || lower.contains("custom")) {
            addGuideIfPresent("bespoke-tailoring", matched);
        }
        if (matched.isEmpty() || lower.contains("siya vastra") || lower.contains("about") || lower.contains("contact") || lower.contains("support") || lower.contains("authentic") || lower.contains("silk mark")) {
            addGuideIfPresent("about-siya-vastra", matched);
        }
        return matched.stream().limit(2).toList();
    }

    private void addGuideIfPresent(String key, List<Map.Entry<String, String>> dest) {
        String text = knowledgeGuides.get(key);
        if (text != null && !text.isBlank()) {
            dest.add(Map.entry(key, text));
        }
    }

    private Map<String, String> loadKnowledgeGuides() {
        Map<String, String> guides = new LinkedHashMap<>();
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:knowledge/*.md");
            for (Resource r : resources) {
                String filename = r.getFilename();
                if (filename == null) continue;
                String key = filename.replaceFirst("\\.md$", "");
                String content = new String(r.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                if (content.length() > 1600) {
                    content = content.substring(0, 1600);
                }
                guides.put(key, content);
            }
        } catch (Exception ex) {
            log.debug("Could not load optional knowledge/*.md resources: {}", ex.getMessage());
        }
        return guides;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void syncCatalogOnStartupAsync() {
        if (!isSpaceConfigured()) return;
        CompletableFuture.runAsync(() -> {
            try {
                syncCatalogToSpace();
            } catch (Exception ex) {
                log.debug("Initial HF RAG catalog sync skipped: {}", ex.getMessage());
            }
        });
    }

    public void syncCatalogAsync() {
        if (!isSpaceConfigured()) return;
        CompletableFuture.runAsync(() -> {
            try {
                syncCatalogToSpace();
            } catch (Exception ex) {
                log.debug("Async HF RAG catalog sync skipped: {}", ex.getMessage());
            }
        });
    }

    @Transactional(readOnly = true)
    public int syncCatalogToSpace() {
        if (!isSpaceConfigured()) return 0;
        List<Product> products = productRepository.findByDeletedFalseOrderByIdDesc();
        List<Map<String, Object>> payloadProducts = new ArrayList<>();
        for (Product p : products) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.getId());
            row.put("name", p.getName());
            row.put("description", p.getDescription());
            row.put("price", p.getPrice());
            row.put("stock", p.getStock());
            row.put("categoryName", p.getCategory() != null ? p.getCategory().getName() : "");
            row.put("audience", p.getAudience() != null ? p.getAudience() : "WOMEN");
            row.put("occasion", p.getOccasion());
            List<String> urls = p.getImages() == null ? List.of() :
                    p.getImages().stream().map(ProductImage::getImageUrl).filter(Objects::nonNull).toList();
            row.put("imageUrls", urls);
            payloadProducts.add(row);
        }

        try {
            String json = objectMapper.writeValueAsString(Map.of("products", payloadProducts));
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(spaceUrl + "/sync-catalog"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            if (!apiSecret.isBlank()) {
                builder.header("X-RAG-Secret", apiSecret);
            }
            HttpResponse<String> resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode node = objectMapper.readTree(resp.body());
                int chunks = node.path("totalChunks").asInt(payloadProducts.size());
                log.info("Synced {} products ({} vectors) to HF RAG Space.", payloadProducts.size(), chunks);
                return chunks;
            }
            log.warn("HF RAG Space /sync-catalog returned HTTP {}", resp.statusCode());
        } catch (Exception ex) {
            log.warn("Could not reach HF RAG Space /sync-catalog: {}", ex.getMessage());
        }
        return 0;
    }

    /** Deterministic grounded retriever over SQL Products, Orders, Coupons & Maison Policies. */
    private ChatResponse answerLocallyFromDatabase(String query, User currentUser) {
        String lower = query.toLowerCase(Locale.ROOT);
        List<String> sources = new ArrayList<>();
        List<RecommendedProduct> matchedProducts = findMatchingProducts(query, lower);
        if (!matchedProducts.isEmpty()) {
            sources.add("catalog-db");
        }

        StringBuilder reply = new StringBuilder();

        if (lower.contains("order") || lower.contains("track") || lower.contains("status")) {
            sources.add("orders-db");
            if (currentUser != null && currentUser.getRole() == Role.CUSTOMER) {
                List<Order> orders = orderRepository.findByUserOrderByCreatedAtDesc(currentUser);
                if (orders.isEmpty()) {
                    reply.append("You haven't placed an order yet on this account. Explore our handcrafted collections below to get started.");
                } else {
                    Order latest = orders.get(0);
                    reply.append("Your latest order #").append(latest.getOrderNumber())
                         .append(" (₹").append(latest.getTotalAmount()).append(") currently has payment status ")
                         .append(latest.getStatus()).append(" and fulfillment stage ")
                         .append(latest.getFulfillmentStatus()).append(". View full live milestones on the Orders page (/orders).");
                }
            } else {
                reply.append("To track your order timeline or retry a payment, please sign in (/login) and visit your Orders page (/orders).");
            }
        } else if (lower.contains("ship") || lower.contains("delivery") || lower.contains("return") || lower.contains("refund")) {
            sources.add("shipping-and-returns");
            reply.append("Orders of ₹5,000+ qualify for complimentary white-glove insured pan-India shipping (2–4 business days after dispatch; ₹250 below ₹5,000). ")
                 .append("We also offer hassle-free 7-day doorstep return pickups on eligible unworn pieces with intact Silk Mark tags.");
        } else if (lower.contains("care") || lower.contains("wash") || lower.contains("clean") || lower.contains("zari") || lower.contains("store")) {
            sources.add("silk-care-guide");
            reply.append("For Banarasi Katan, Kanjeevaram silks, and velvet bandhgalas: dry clean only, wrap in breathable unbleached muslin cloth (never plastic), ")
                 .append("and refold along alternating creases every 3 months to preserve pure zari brilliance.");
        } else if (lower.contains("tailor") || lower.contains("blouse") || lower.contains("pico") || lower.contains("size") || lower.contains("fit") || lower.contains("alter")) {
            sources.add("bespoke-tailoring");
            reply.append("Siya Vastra includes complimentary custom blouse stitching & fall-pico finishing with sarees, plus custom chest/sleeve notes on Men's Sherwanis & Bandhgalas—just enter your sizing note in Quick View or on the Product page.");
        } else if (lower.contains("coupon") || lower.contains("promo") || lower.contains("discount") || lower.contains("offer")) {
            sources.add("coupons-db");
            List<Map<String, Object>> coupons = couponService.listActiveCoupons();
            if (coupons.isEmpty()) {
                reply.append("No promotional codes are active right now. Check back soon or explore our immediate-dispatch couture.");
            } else {
                reply.append("Active Privé promo codes: ");
                for (int i = 0; i < coupons.size(); i++) {
                    Map<String, Object> c = coupons.get(i);
                    if (i > 0) reply.append(" • ");
                    reply.append(c.get("code")).append(" (").append(c.get("description")).append(")");
                }
                reply.append(". Apply them directly inside your Shopping Bag or Checkout.");
            }
        } else if (!matchedProducts.isEmpty()) {
            reply.append("Here are handcrafted Siya Vastra creations tailored to your query:");
        } else {
            sources.add("about-siya-vastra");
            reply.append("Namaste! I am Siya, your Siya Vastra Atelier Stylist. Ask me about bridal or wedding sarees, men's zardozi sherwanis & bandhgalas, silk care, custom tailoring, shipping, returns, or active Privé offers—or contact concierge@siyavastra.com.");
        }

        ChatResponse res = new ChatResponse();
        res.setReply(reply.toString());
        res.setProducts(matchedProducts);
        res.setSources(sources);
        res.setMode("local-db-rag");
        return res;
    }

    private List<RecommendedProduct> findMatchingProducts(String rawQuery, String lower) {
        BigDecimal maxPrice = extractPriceCeiling(rawQuery);
        String audienceHint = null;
        if (lower.matches(".*\\b(men|mens|man|groom|sherwani|bandhgala|achkan|dhoti|kurta)\\b.*")) {
            audienceHint = "MEN";
        } else if (lower.matches(".*\\b(women|womens|woman|bridal|saree|sarees|lehenga|anarkali)\\b.*")) {
            audienceHint = "WOMEN";
        }

        Set<String> stopWords = Set.of(
                "show", "me", "the", "a", "an", "for", "and", "or", "with", "under", "below",
                "less", "than", "in", "on", "of", "to", "is", "are", "best", "good", "please",
                "looking", "want", "find", "price", "rs", "inr", "outfit", "outfits", "wear"
        );
        List<String> tokens = Arrays.stream(lower.replaceAll("[^a-z0-9 ]", " ").split("\\s+"))
                .filter(t -> t.length() >= 3 && !stopWords.contains(t) && !t.matches("\\d+k?"))
                .toList();

        if (tokens.isEmpty() && audienceHint == null && maxPrice == null) {
            return List.of();
        }

        List<Product> all = productRepository.findByDeletedFalse();
        record ScoredProduct(Product p, int score) {}
        List<ScoredProduct> scored = new ArrayList<>();

        for (Product p : all) {
            if (maxPrice != null && p.getPrice().compareTo(maxPrice) > 0) {
                continue;
            }
            String prodAudience = p.getAudience() != null ? p.getAudience().toUpperCase(Locale.ROOT) : "WOMEN";
            if (audienceHint != null && !prodAudience.equals(audienceHint) && !prodAudience.equals("UNISEX")) {
                continue;
            }

            String hay = (
                    p.getName() + " " +
                    (p.getCategory() != null ? p.getCategory().getName() : "") + " " +
                    (p.getOccasion() != null ? p.getOccasion() : "") + " " +
                    p.getDescription() + " " + prodAudience
            ).toLowerCase(Locale.ROOT);

            int score = audienceHint != null && prodAudience.equals(audienceHint) ? 2 : 0;
            for (String tok : tokens) {
                if (hay.contains(tok)) {
                    score += p.getName().toLowerCase(Locale.ROOT).contains(tok) ? 4 : 2;
                }
            }
            if (score > 0 && p.getStock() > 0) score += 1;
            if (score >= 2 || (tokens.isEmpty() && audienceHint != null)) {
                scored.add(new ScoredProduct(p, score));
            }
        }

        scored.sort(Comparator.comparingInt(ScoredProduct::score).reversed()
                .thenComparing(sp -> sp.p().getStock(), Comparator.reverseOrder()));

        return scored.stream().limit(3).map(sp -> {
            Product p = sp.p();
            RecommendedProduct rp = new RecommendedProduct();
            rp.setId(p.getId());
            rp.setName(p.getName());
            rp.setPrice(p.getPrice());
            rp.setStock(p.getStock());
            rp.setCategoryName(p.getCategory() != null ? p.getCategory().getName() : "");
            rp.setAudience(p.getAudience() != null ? p.getAudience() : "WOMEN");
            rp.setOccasion(p.getOccasion());
            String firstImg = p.getImages() != null && !p.getImages().isEmpty()
                    ? p.getImages().get(0).getImageUrl()
                    : "";
            rp.setImageUrl(firstImg);
            rp.setUrl("/products/" + p.getId());
            return rp;
        }).toList();
    }

    private BigDecimal extractPriceCeiling(String query) {
        Matcher m = PRICE_CEILING_PATTERN.matcher(query);
        if (!m.find()) return null;
        try {
            double val = Double.parseDouble(m.group(1).replace(",", ""));
            if (m.group(2) != null && m.group(2).equalsIgnoreCase("k")) {
                val *= 1000.0;
            }
            return BigDecimal.valueOf(val);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
