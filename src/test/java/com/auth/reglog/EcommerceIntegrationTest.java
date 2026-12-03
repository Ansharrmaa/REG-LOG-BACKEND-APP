package com.auth.reglog;

import com.auth.reglog.dto.request.AdminUpdateProductRequest;
import com.auth.reglog.dto.request.InitiatePaymentRequest;
import com.auth.reglog.dto.request.ShippingAddressRequest;
import com.auth.reglog.dto.response.OrderResponse;
import com.auth.reglog.dto.response.PaymentInitiationResponse;
import com.auth.reglog.entity.*;
import com.auth.reglog.exception.PaymentException;
import com.auth.reglog.repository.*;
import com.auth.reglog.security.JwtTokenProvider;
import com.auth.reglog.service.CartService;
import com.auth.reglog.service.EmailService;
import com.auth.reglog.service.GoogleAuthService;
import com.auth.reglog.service.RagChatService;
import com.auth.reglog.service.payment.OrderFulfillmentService;
import com.auth.reglog.service.payment.OrderService;
import com.auth.reglog.service.payment.PaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EcommerceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private TokenRepository tokenRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CartService cartService;
    @Autowired private PaymentService paymentService;
    @Autowired private OrderService orderService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private EmailService emailService;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RagChatService ragChatService;
    @MockitoSpyBean private GoogleAuthService googleAuthService;
    @MockitoBean private JavaMailSender javaMailSender;

    private User customer;
    private User admin;
    private Product saree;
    private Product lowStockSaree;
    private String customerJwt;
    private String adminJwt;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setUsername("test_patron_" + UUID.randomUUID().toString().substring(0, 6));
        customer.setEmail("patron_" + UUID.randomUUID().toString().substring(0, 6) + "@example.com");
        customer.setPassword(passwordEncoder.encode("Secret@123"));
        customer.setRole(Role.CUSTOMER);
        customer.setActive(true);
        customer = userRepository.save(customer);

        admin = new User();
        admin.setUsername("test_admin_" + UUID.randomUUID().toString().substring(0, 6));
        admin.setEmail("admin_" + UUID.randomUUID().toString().substring(0, 6) + "@example.com");
        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin = userRepository.save(admin);

        when(javaMailSender.createMimeMessage())
                .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        customerJwt = issueSessionToken(customer);
        adminJwt = issueSessionToken(admin);

        Category category = categoryRepository.findAll().stream().findFirst().orElseGet(() -> {
            Category c = new Category();
            c.setName("Test Heritage Silks " + UUID.randomUUID().toString().substring(0, 4));
            return categoryRepository.save(c);
        });

        saree = createProduct("Test Banarasi Zari", new BigDecimal("24000.00"), 10, category);
        lowStockSaree = createProduct("Rare Patola Silk", new BigDecimal("52000.00"), 3, category);
    }

    private Product createProduct(String name, BigDecimal price, int stock, Category category) {
        Product p = new Product();
        p.setName(name);
        p.setDescription("Handwoven couture silk test piece.");
        p.setPrice(price);
        p.setStock(stock);
        p.setCategory(category);
        p.setDeleted(false);
        ProductImage img = new ProductImage();
        img.setProduct(p);
        img.setImageUrl("https://images.unsplash.com/photo-1610030469983-98e550d6193c");
        p.getImages().add(img);
        return productRepository.save(p);
    }

    private String issueSessionToken(User user) {
        String jwt = jwtTokenProvider.generateToken(user.getId(), UUID.randomUUID().toString());
        Token token = new Token();
        token.setUser(user);
        token.setToken(jwt);
        token.setExpiryTime(Instant.now().plus(1, ChronoUnit.HOURS));
        tokenRepository.save(token);
        return jwt;
    }

    private ShippingAddressRequest sampleAddress() {
        ShippingAddressRequest addr = new ShippingAddressRequest();
        addr.setFullName("Ananya Sharma");
        addr.setPhone("9876543210");
        addr.setAddressLine1("42 Residency Road");
        addr.setCity("Bengaluru");
        addr.setState("Karnataka");
        addr.setPostalCode("560076");
        addr.setCountry("India");
        return addr;
    }

    @Test
    @DisplayName("CartService adds, updates quantity, and totals items accurately")
    void cartServiceLifecycle() {
        cartService.addToCart(customer, saree.getId(), 2, "Fall & Pico finish");
        var cartDto = cartService.getCart(customer);
        assertEquals(1, cartDto.getItems().size());
        assertEquals(2, cartDto.getItems().get(0).getQuantity());
        assertEquals(0, new BigDecimal("48000.00").compareTo(cartDto.getSummary().getSubtotal()));

        cartService.updateCartItem(customer, saree.getId(), 3);
        cartDto = cartService.getCart(customer);
        assertEquals(0, new BigDecimal("72000.00").compareTo(cartDto.getSummary().getSubtotal()));
    }

    @Test
    @DisplayName("PaymentService COD checkout, OrderService fulfillment, GST invoice PDF & cancellation restore stock")
    void paymentAndOrderLifecycle() throws Exception {
        cartService.addToCart(customer, saree.getId(), 2, null);

        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setProvider(PaymentProvider.COD);
        req.setIdempotencyKey("idem-" + UUID.randomUUID());
        req.setShippingAddress(sampleAddress());

        PaymentInitiationResponse res = paymentService.initiatePayment(customer, req);
        assertEquals(OrderStatus.SUCCESS, res.getOrderStatus());
        entityManager.flush();
        entityManager.clear();
        assertEquals(8, productRepository.findById(saree.getId()).orElseThrow().getStock());

        // Invoice endpoint returns valid PDF bytes
        byte[] pdfBytes = mockMvc.perform(get("/api/orders/" + res.getOrderNumber() + "/invoice")
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertTrue(new String(pdfBytes, 0, 8).startsWith("%PDF-1.4"));

        // Self-service cancel before shipping restores stock
        OrderResponse cancelled = orderService.cancelOrder(customer, res.getOrderNumber());
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(FulfillmentStatus.CANCELLED, cancelled.getFulfillmentStatus());
        assertFalse(cancelled.isCancellable());
        entityManager.flush();
        entityManager.clear();
        assertEquals(10, productRepository.findById(saree.getId()).orElseThrow().getStock());
    }

    @Test
    @DisplayName("OrderService blocks cancellation once shipped")
    void cancelBlockedAfterShipped() {
        cartService.addToCart(customer, saree.getId(), 1, null);
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setProvider(PaymentProvider.COD);
        req.setIdempotencyKey("idem-ship-" + UUID.randomUUID());
        req.setShippingAddress(sampleAddress());

        PaymentInitiationResponse res = paymentService.initiatePayment(customer, req);
        OrderResponse shipped = orderService.updateFulfillmentStatus(res.getOrderNumber(), FulfillmentStatus.SHIPPED);
        assertEquals(FulfillmentStatus.SHIPPED, shipped.getFulfillmentStatus());
        assertFalse(shipped.isCancellable());

        assertThrows(PaymentException.class, () -> orderService.cancelOrder(customer, res.getOrderNumber()));
    }

    @Test
    @DisplayName("Saved addresses CRUD and public PIN serviceability endpoints")
    void savedAddressesAndServiceability() throws Exception {
        mockMvc.perform(get("/api/addresses/serviceability").param("postalCode", "560076"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceable").value(true))
                .andExpect(jsonPath("$.data.postalCode").value("560076"));

        String payload = objectMapper.writeValueAsString(Map.of(
                "label", "Home",
                "addressLine1", "18 Lavelle Road",
                "city", "Bengaluru",
                "state", "Karnataka",
                "postalCode", "560001",
                "makeDefault", true
        ));

        mockMvc.perform(post("/api/addresses")
                        .cookie(new Cookie("authToken", customerJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("Home"))
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    @Test
    @DisplayName("Admin endpoints enforce ADMIN role and support product editing + low-stock alerts + orders")
    void adminEndpointsSecurityAndOperations() throws Exception {
        // Customer role rejected with 403
        mockMvc.perform(get("/admin/orders")
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isForbidden());

        // Low stock endpoint returns items with stock <= 5
        mockMvc.perform(get("/admin/products/low-stock").param("threshold", "5")
                        .cookie(new Cookie("authToken", adminJwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", hasItem("Rare Patola Silk")));

        // Edit existing product price and stock
        AdminUpdateProductRequest updateReq = new AdminUpdateProductRequest();
        updateReq.setName("Rare Patola Silk — Restocked");
        updateReq.setDescription("Restocked museum-grade Patola weave.");
        updateReq.setPrice(new BigDecimal("54999.00"));
        updateReq.setStock(12);

        mockMvc.perform(put("/admin/products/" + lowStockSaree.getId())
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stock").value(12))
                .andExpect(jsonPath("$.data.price").value(54999.0));
    }

    @Test
    @DisplayName("Customer submits Concierge support ticket and Admin replies + resolves it")
    void supportTicketConciergeFlow() throws Exception {
        String ticketPayload = objectMapper.writeValueAsString(Map.of(
                "orderNumber", "ORD-TEST1001",
                "category", "DELIVERY_DELAY",
                "subject", "Please check shipment status",
                "message", "My heirloom saree hasn't updated since yesterday."
        ));

        String responseBody = mockMvc.perform(post("/api/support/tickets")
                        .cookie(new Cookie("authToken", customerJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ticketNumber").value(org.hamcrest.Matchers.startsWith("TCK-")))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String ticketNumber = objectMapper.readTree(responseBody).path("data").path("ticketNumber").asText();

        // Customer sees ticket in /api/support/tickets
        mockMvc.perform(get("/api/support/tickets")
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ticketNumber", hasItem(ticketNumber)));

        // Non-admin blocked from /admin/support/tickets
        mockMvc.perform(get("/admin/support/tickets")
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isForbidden());

        // Admin replies & marks RESOLVED
        String replyPayload = objectMapper.writeValueAsString(Map.of(
                "replyNote", "Dispatched via BlueDart Insured Express, arrives tomorrow.",
                "status", "RESOLVED"
        ));

        mockMvc.perform(put("/admin/support/tickets/" + ticketNumber + "/reply")
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replyPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.adminReply").value("Dispatched via BlueDart Insured Express, arrives tomorrow."));
    }

    @Test
    @DisplayName("Google Sign-In provisions verified customer account and sets authToken cookie")
    void googleLoginFlow() throws Exception {
        String googleEmail = "google.patron." + UUID.randomUUID().toString().substring(0, 6) + "@gmail.com";
        JsonNode mockClaims = objectMapper.readTree(objectMapper.writeValueAsString(Map.of(
                "email", googleEmail,
                "email_verified", "true",
                "name", "Meera Kapoor",
                "aud", ""
        )));
        doReturn(mockClaims).when(googleAuthService).fetchGoogleTokenClaims(anyString());

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("credential", "valid-google-id-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(googleEmail))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(cookie().exists("authToken"));

        assertTrue(userRepository.findByEmail(googleEmail).isPresent());
    }

    @Test
    @DisplayName("Luxury HTML emails render order details + thank-you note on success and failure guidance on failed payment")
    void luxurySuccessAndFailureOrderEmails() throws Exception {
        cartService.addToCart(customer, saree.getId(), 1, "Gold Zari Pallu edging");
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setProvider(PaymentProvider.COD);
        req.setIdempotencyKey("idem-mail-" + UUID.randomUUID());
        req.setShippingAddress(sampleAddress());

        PaymentInitiationResponse res = paymentService.initiatePayment(customer, req);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender, atLeastOnce()).send(captor.capture());

        MimeMessage successMail = captor.getValue();
        assertTrue(successMail.getSubject().contains(res.getOrderNumber()));
        assertTrue(successMail.getSubject().contains("Thank You"));

        Order persisted = orderRepository.findByOrderNumber(res.getOrderNumber()).orElseThrow();
        Payment payment = paymentRepository.findByOrderOrderByAttemptNumberDesc(persisted).get(0);
        emailService.sendOrderPaymentFailedEmail(persisted, payment, "Card authentication timed out");

        verify(javaMailSender, atLeast(2)).send(captor.capture());
        MimeMessage failedMail = captor.getValue();
        assertTrue(failedMail.getSubject().contains("Payment Incomplete"));
        assertTrue(failedMail.getSubject().contains(res.getOrderNumber()));
    }

    @Test
    @DisplayName("Back-in-Stock alert subscription deduplicates guests and triggers Gmail alert on Admin restock")
    void backInStockSubscriptionAndRestockAutoEmail() throws Exception {
        lowStockSaree.setStock(0);
        productRepository.save(lowStockSaree);

        // In-stock product should reject stock alert
        mockMvc.perform(post("/api/products/" + saree.getId() + "/stock-alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "shopper@gmail.com"))))
                .andExpect(status().isBadRequest());

        // Guest subscribes to out-of-stock saree
        mockMvc.perform(post("/api/products/" + lowStockSaree.getId() + "/stock-alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "waiting.bride@gmail.com",
                                "customerName", "Ananya"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribed").value(true))
                .andExpect(jsonPath("$.data.alreadySubscribed").value(false));

        // Duplicate subscription does not create a second pending alert
        mockMvc.perform(post("/api/products/" + lowStockSaree.getId() + "/stock-alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "Waiting.Bride@gmail.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.alreadySubscribed").value(true));

        // Admin restocks SKU from 0 -> 5
        AdminUpdateProductRequest updateReq = new AdminUpdateProductRequest();
        updateReq.setName(lowStockSaree.getName());
        updateReq.setDescription(lowStockSaree.getDescription());
        updateReq.setPrice(lowStockSaree.getPrice());
        updateReq.setStock(5);
        updateReq.setCategoryId(lowStockSaree.getCategory().getId());

        mockMvc.perform(put("/admin/products/" + lowStockSaree.getId())
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stock").value(5))
                .andExpect(jsonPath("$.data.notifiedSubscribersCount").value(1));

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender, times(1)).send(captor.capture());
        MimeMessage restockEmail = captor.getValue();
        assertTrue(restockEmail.getSubject().contains("Back in Stock at Siya Vastra"));
        assertTrue(restockEmail.getSubject().contains(lowStockSaree.getName()));

        mockMvc.perform(get("/api/products/" + lowStockSaree.getId() + "/stock-alerts/status")
                        .param("email", "waiting.bride@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribed").value(false));
    }

    @Test
    @DisplayName("Catalog supports Men's/Women's audience segmentation and Occasion Store filtering")
    void audienceAndOccasionCatalogFiltering() throws Exception {
        String mensJson = mockMvc.perform(get("/api/products")
                        .param("audience", "MEN")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(greaterThanOrEqualTo(18))))
                .andExpect(jsonPath("$.products[*].audience", everyItem(anyOf(equalTo("MEN"), equalTo("UNISEX")))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode mensProducts = objectMapper.readTree(mensJson).get("products");
        java.util.Set<String> seenImages = new java.util.HashSet<>();
        for (JsonNode prod : mensProducts) {
            JsonNode urlsNode = prod.path("imageUrls");
            assertTrue(urlsNode.isArray() && !urlsNode.isEmpty(),
                    "Menswear product should define at least one primary image: " + prod.path("name").asText());
            String img = urlsNode.get(0).asText();
            assertFalse(img.isBlank(), "Menswear image URL should not be blank: " + prod.path("name").asText());
            assertTrue(seenImages.add(img),
                    "Duplicate menswear product image detected: " + img + " for " + prod.path("name").asText());
        }

        mockMvc.perform(get("/api/products")
                        .param("occasion", "Bridal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.products[*].occasion", everyItem(equalTo("Bridal"))));
    }

    @Test
    @DisplayName("Patron reviews support unauthenticated reads, upsert updates, verified-buyer detection, catalog enrichment, and deletion")
    void productReviewsLifecycleAndVerifiedBuyerTagging() throws Exception {
        // 1. Anonymous user can read reviews summary, cannot submit a review
        mockMvc.perform(get("/api/products/" + saree.getId() + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewCount").value(0))
                .andExpect(jsonPath("$.data.averageRating").value(0.0));

        mockMvc.perform(post("/api/products/" + saree.getId() + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 5, "comment", "Lovely fabric"))))
                .andExpect(status().isUnauthorized());

        // 2. Non-purchasing patron submits a 4-star review
        String firstCreate = mockMvc.perform(post("/api/products/" + saree.getId() + "/reviews")
                        .cookie(new Cookie("authToken", customerJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "rating", 4,
                                "title", "Elegant weave",
                                "comment", "Rich handloom pallu with crisp zari detailing."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewCount").value(1))
                .andExpect(jsonPath("$.data.verifiedCount").value(0))
                .andExpect(jsonPath("$.data.averageRating").value(4.0))
                .andExpect(jsonPath("$.data.reviews[0].verifiedPurchase").value(false))
                .andExpect(jsonPath("$.data.reviews[0].canDelete").value(true))
                .andReturn().getResponse().getContentAsString();

        long reviewId = objectMapper.readTree(firstCreate).path("data").path("reviews").get(0).path("id").asLong();

        // 3. Same patron completes a COD purchase and updates review -> automatically becomes Verified Buyer
        cartService.addToCart(customer, saree.getId(), 1, "Standard silk finish");
        InitiatePaymentRequest codReq = new InitiatePaymentRequest();
        codReq.setProvider(PaymentProvider.COD);
        codReq.setIdempotencyKey("idem-review-" + UUID.randomUUID());
        codReq.setShippingAddress(sampleAddress());
        paymentService.initiatePayment(customer, codReq);

        mockMvc.perform(post("/api/products/" + saree.getId() + "/reviews")
                        .cookie(new Cookie("authToken", customerJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "rating", 5,
                                "title", "Verified Heirloom",
                                "comment", "Delivered on time and draped beautifully at our family wedding."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewCount").value(1))
                .andExpect(jsonPath("$.data.verifiedCount").value(1))
                .andExpect(jsonPath("$.data.averageRating").value(5.0))
                .andExpect(jsonPath("$.data.currentUserPurchased").value(true))
                .andExpect(jsonPath("$.data.reviews[0].verifiedPurchase").value(true));

        // 4. Product detail and Top Rated sort reflect updated ratings
        mockMvc.perform(get("/api/products/" + saree.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.reviewCount").value(1));

        mockMvc.perform(get("/api/products").param("sort", "top_rated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].averageRating").value(5.0));

        // 5. Patron removes own review cleanly
        mockMvc.perform(delete("/api/products/" + saree.getId() + "/reviews/" + reviewId)
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewCount").value(0));
    }

    @Test
    @DisplayName("Multi-token search matches all keywords across name, category, audience, and occasion")
    void multiTokenCatalogSearchAndScoping() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("q", "emerald sherwani")
                        .param("audience", "MEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.products[*].name", hasItem(containsStringIgnoringCase("Emerald"))));
    }

    @Test
    @DisplayName("ADMIN accounts are forbidden from adding to bag or initiating customer orders")
    void adminCannotAddToCartOrInitiateOrder() throws Exception {
        String cartPayload = """
                {
                  "productId": %d,
                  "quantity": 1
                }
                """.formatted(saree.getId());

        mockMvc.perform(post("/api/cart/add")
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cartPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsStringIgnoringCase("Administrator accounts cannot")));

        mockMvc.perform(get("/api/cart")
                        .cookie(new Cookie("authToken", adminJwt)))
                .andExpect(status().isForbidden());

        String paymentPayload = """
                {
                  "provider": "COD",
                  "idempotencyKey": "admin-order-block-check",
                  "shippingAddress": {
                    "fullName": "Admin User",
                    "phone": "9876543210",
                    "addressLine1": "10 Atelier Lane",
                    "city": "Jaipur",
                    "state": "Rajasthan",
                    "postalCode": "302001",
                    "country": "India"
                  }
                }
                """;

        mockMvc.perform(post("/api/payments/initiate")
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsStringIgnoringCase("Administrator accounts cannot")));

        // Admin console APIs remain accessible
        mockMvc.perform(get("/admin/orders")
                        .cookie(new Cookie("authToken", adminJwt)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Admin time-series endpoint computes real AOV, conversion counts, and multi-image addProduct works")
    void adminTimeSeriesAndMultiImageCatalogFlow() throws Exception {
        mockMvc.perform(get("/admin/reports/timeseries")
                        .param("period", "DAILY")
                        .cookie(new Cookie("authToken", adminJwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.periodType").value("DAILY"))
                .andExpect(jsonPath("$.data.points", hasSize(7)))
                .andExpect(jsonPath("$.data.averageOrderValue").isNumber())
                .andExpect(jsonPath("$.data.conversionRatePct").isNumber());

        String multiImgProductJson = """
                {
                  "name": "Rajwada Crimson Bridal Saree",
                  "description": "Multi-image handwoven silk couture bridal creation.",
                  "price": 45999,
                  "stock": 8,
                  "categoryId": %d,
                  "audience": "WOMEN",
                  "occasion": "Bridal",
                  "imageUrls": [
                    "/uploads/products/primary.jpg",
                    "/uploads/products/detail-1.jpg",
                    "/uploads/products/detail-2.jpg"
                  ]
                }
                """.formatted(saree.getCategory().getId());

        mockMvc.perform(post("/admin/products")
                        .cookie(new Cookie("authToken", adminJwt))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(multiImgProductJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.audience").value("WOMEN"))
                .andExpect(jsonPath("$.data.occasion").value("Bridal"))
                .andExpect(jsonPath("$.data.imageUrls", hasSize(3)));
    }

    @Test
    @DisplayName("RAG Chatbot supports guest local DB fallback, admin catalog sync, and external HF Space proxy")
    void ragConciergeLocalAndHuggingFaceSpaceProxyFlow() throws Exception {
        // 1. Blank query rejected with 400
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"   \"}"))
                .andExpect(status().isBadRequest());

        // 2. Guest shipping policy query works via local DB RAG fallback
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"What is the shipping and return policy?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value("local-db-rag"))
                .andExpect(jsonPath("$.data.reply", containsStringIgnoringCase("7-day")))
                .andExpect(jsonPath("$.data.sources", hasItem("shipping-and-returns")));

        // 3. Guest catalog query returns grounded DB products
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Show me emerald sherwani options\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.products", hasSize(greaterThanOrEqualTo(1))));

        // 4. Non-admin blocked from /admin/chat/sync
        mockMvc.perform(post("/admin/chat/sync")
                        .cookie(new Cookie("authToken", customerJwt)))
                .andExpect(status().isForbidden());

        // 5. Simulate external Hugging Face Docker Space server
        HttpServer mockHfSpace = HttpServer.create(new InetSocketAddress(0), 0);
        mockHfSpace.createContext("/sync-catalog", exchange -> {
            String secret = exchange.getRequestHeaders().getFirst("X-RAG-Secret");
            int code = "hf-test-secret".equals(secret) ? 200 : 403;
            byte[] bytes = "{\"status\":\"indexed\",\"totalChunks\":36}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        mockHfSpace.createContext("/ask", exchange -> {
            String secret = exchange.getRequestHeaders().getFirst("X-RAG-Secret");
            int code = "hf-test-secret".equals(secret) ? 200 : 403;
            byte[] bytes = """
                    {
                      "reply": "Curated directly from our Hugging Face Space RAG index for your occasion.",
                      "mode": "hf-rag-space",
                      "sources": ["product-15", "bespoke-tailoring"],
                      "products": [
                        {
                          "id": 15,
                          "name": "Nizam Emerald Silk Achkan Sherwani Set",
                          "price": 54999,
                          "stock": 7,
                          "categoryName": "Men's Royal Sherwanis",
                          "url": "/products/15"
                        }
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(code, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        mockHfSpace.start();

        try {
            int port = mockHfSpace.getAddress().getPort();
            ragChatService.setSpaceConfigForTest("http://localhost:" + port, "hf-test-secret");

            mockMvc.perform(post("/admin/chat/sync")
                            .cookie(new Cookie("authToken", adminJwt)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.spaceConfigured").value(true))
                    .andExpect(jsonPath("$.data.totalChunks").value(36));

            mockMvc.perform(post("/api/chat")
                            .cookie(new Cookie("authToken", customerJwt))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\":\"Suggest wedding wear\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.mode").value("hf-rag-space"))
                    .andExpect(jsonPath("$.data.reply", containsString("Hugging Face Space RAG")))
                    .andExpect(jsonPath("$.data.products[0].id").value(15));
        } finally {
            ragChatService.setSpaceConfigForTest("", "");
            mockHfSpace.stop(0);
        }
    }
}
