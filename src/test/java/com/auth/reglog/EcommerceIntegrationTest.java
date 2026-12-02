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
import com.auth.reglog.service.payment.OrderService;
import com.auth.reglog.service.payment.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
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
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private PasswordEncoder passwordEncoder;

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
                .andExpect(jsonPath("$.data.ticketNumber").value(startsWith("TCK-")))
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
}
