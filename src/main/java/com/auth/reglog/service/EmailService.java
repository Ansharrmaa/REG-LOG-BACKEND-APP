package com.auth.reglog.service;

import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderItem;
import com.auth.reglog.entity.Payment;
import com.auth.reglog.entity.Product;
import com.auth.reglog.entity.SupportTicket;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Email service supporting Port-443 HTTPS delivery (Webhook / Brevo / Resend)
 * for cloud hosts like Render Free Tier that block outbound SMTP ports,
 * with automatic fallback to Spring JavaMailSender SMTP for local or paid hosts.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter INDIA_DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.of("Asia/Kolkata"));
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(10);

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.mail.from:noreply@siyavastra.com}")
    private String fromAddress;

    @Value("${app.mail.sender-name:Siya Vastra Couture}")
    private String senderName;

    @Value("${app.mail.webhook-url:}")
    private String webhookUrl;

    @Value("${app.mail.webhook-secret:}")
    private String webhookSecret;

    @Value("${app.mail.brevo-api-key:}")
    private String brevoApiKey;

    @Value("${app.mail.resend-api-key:}")
    private String resendApiKey;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Value("${app.cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigins;

    @Autowired
    public EmailService(JavaMailSender mailSender, ObjectMapper objectMapper) {
        this(
                mailSender,
                objectMapper,
                HttpClient.newBuilder()
                        .connectTimeout(HTTP_TIMEOUT)
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build()
        );
    }

    EmailService(JavaMailSender mailSender, ObjectMapper objectMapper, HttpClient httpClient) {
        this.mailSender = mailSender;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
        this.httpClient = httpClient;
    }

    /**
     * Send the 6-digit password recovery OTP to the user's registered Gmail/email address.
     */
    public void sendOtpEmail(String toEmail, String recipientName, String otp, int expiryMinutes) {
        try {
            dispatchHtmlEmail(
                    toEmail,
                    "Siya Vastra — Your Password Recovery OTP",
                    buildOtpEmailBody(recipientName, otp, expiryMinutes)
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to send OTP email: " + e.getMessage(), e);
        }
    }

    /**
     * Sends a luxury HTML order confirmation receipt with thank-you note and payment details.
     */
    public void sendOrderConfirmationEmail(Order order) {
        sendOrderConfirmationEmail(order, null);
    }

    public void sendOrderConfirmationEmail(Order order, Payment payment) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        String providerLabel = payment != null && payment.getProvider() != null
                ? payment.getProvider().name()
                : "ONLINE / COD";
        String paymentRef = payment != null && payment.getProviderPaymentId() != null && !payment.getProviderPaymentId().isBlank()
                ? payment.getProviderPaymentId()
                : (payment != null && "COD".equals(providerLabel) ? "Payable on Delivery" : "Confirmed");

        String subject = "Thank You for Your Siya Vastra Order — #" + order.getOrderNumber();
        String html = buildLuxuryOrderEmailHtml(
                order,
                true,
                "Order Confirmed — With Gratitude",
                "Thank you for choosing Siya Vastra. Every thread in your curation is woven with centuries of Indian craftsmanship, and we are honoured to drape you in timeless elegance.",
                providerLabel,
                paymentRef,
                null
        );
        sendOrderHtmlEmail(order.getUser().getEmail(), subject, html);
    }

    /**
     * Sends a graceful HTML email when a payment fails or is abandoned, including complete order details and retry guidance.
     */
    public void sendOrderPaymentFailedEmail(Order order, Payment payment, String failureReason) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        String providerLabel = payment != null && payment.getProvider() != null
                ? payment.getProvider().name()
                : "RAZORPAY";
        String paymentRef = payment != null && payment.getProviderOrderId() != null
                ? payment.getProviderOrderId()
                : order.getOrderNumber();

        String cleanReason = failureReason != null && !failureReason.isBlank()
                ? failureReason
                : "The payment could not be authorized by the bank or gateway.";

        String subject = "Siya Vastra Payment Incomplete — Order #" + order.getOrderNumber();
        String html = buildLuxuryOrderEmailHtml(
                order,
                false,
                "Payment Not Completed — Your Bag Awaits",
                "We noticed your payment attempt for this curated order did not go through. Please rest assured your selection details remain saved on Order #"
                        + order.getOrderNumber() + " so you can retry securely anytime.",
                providerLabel,
                paymentRef,
                cleanReason
        );
        sendOrderHtmlEmail(order.getUser().getEmail(), subject, html);
    }

    /**
     * Sends an HTML order tracking / cancellation update email.
     */
    public void sendOrderStatusUpdateEmail(Order order, String headline, String summary) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        sendOrderHtmlEmail(
                order.getUser().getEmail(),
                "Siya Vastra Order Update — #" + order.getOrderNumber() + " (" + headline + ")",
                buildLuxuryOrderEmailHtml(order, true, headline, summary, "VERIFIED ORDER", order.getOrderNumber(), null)
        );
    }

    /**
     * Sends a non-blocking concierge reply email when an admin responds to a customer ticket.
     */
    public void sendSupportTicketReplyEmail(SupportTicket ticket) {
        if (ticket == null || ticket.getCustomerEmail() == null) {
            return;
        }
        String html = """
            <html>
            <body style="font-family: Georgia, serif; background: #faf8f6; padding: 24px; color: #1e293b;">
              <div style="max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 16px; border: 1px solid #fecdd3; overflow: hidden;">
                <div style="background: #881337; color: #ffffff; padding: 20px 24px;">
                  <div style="font-size: 11px; letter-spacing: 2px; text-transform: uppercase; color: #fde68a;">Siya Vastra Concierge</div>
                  <h2 style="margin: 6px 0 0 0; font-size: 20px;">Update on Ticket %s (%s)</h2>
                </div>
                <div style="padding: 24px; font-family: Arial, sans-serif; font-size: 14px; color: #334155;">
                  <p>Dear %s,</p>
                  <p>Our Couture Concierge has responded to your inquiry regarding <strong>%s</strong>:</p>
                  <div style="background: #fff1f2; border-left: 4px solid #881337; padding: 14px 16px; border-radius: 8px; margin: 16px 0;">
                    %s
                  </div>
                  <p style="font-size: 12px; color: #64748b;">Current Status: <strong>%s</strong></p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                escapeHtml(ticket.getTicketNumber()),
                ticket.getStatus().name(),
                escapeHtml(ticket.getCustomerName()),
                escapeHtml(ticket.getSubject()),
                escapeHtml(ticket.getAdminReply() != null ? ticket.getAdminReply() : "Status updated by our concierge team."),
                ticket.getStatus().name()
        );
        sendOrderHtmlEmail(
                ticket.getCustomerEmail(),
                "Siya Vastra Concierge — Ticket " + ticket.getTicketNumber(),
                html
        );
    }

    /**
     * Sends a Back-in-Stock priority notification email to subscribed shoppers when a restocked saree returns.
     */
    public void sendBackInStockEmail(String toEmail, String customerName, Product product) {
        if (toEmail == null || toEmail.isBlank() || product == null) {
            return;
        }
        String displayName = (customerName != null && !customerName.isBlank()) ? escapeHtml(customerName) : "Valued Patron";
        String baseUrl = allowedOrigins != null && !allowedOrigins.isBlank()
                ? allowedOrigins.split(",")[0].trim()
                : "http://localhost:5173";
        String productUrl = baseUrl + "/products/" + product.getId();
        String formattedPrice = product.getPrice() != null ? product.getPrice().toPlainString() : "0";

        String html = """
            <html>
            <body style="font-family: Georgia, serif; background: #faf8f6; padding: 24px; color: #1e293b;">
              <div style="max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 18px; border: 1px solid #fecdd3; overflow: hidden;">
                <div style="background: #881337; color: #ffffff; padding: 24px;">
                  <div style="font-family: Arial, sans-serif; font-size: 10px; letter-spacing: 2px; text-transform: uppercase; color: #fde68a;">Siya Vastra Couture Alert</div>
                  <h2 style="margin: 8px 0 0 0; font-size: 22px;">Back in Stock — Reserve Your Weave</h2>
                </div>
                <div style="padding: 26px; font-family: Arial, sans-serif; font-size: 14px; color: #334155;">
                  <p style="margin-top:0;">Dear <strong>%s</strong>,</p>
                  <p>Good news from our master atelier — the handcrafted creation you were waiting for has just been restocked in limited pieces:</p>
                  <div style="background: #fff1f2; border: 1px solid #fecdd3; border-radius: 14px; padding: 18px; margin: 18px 0;">
                    <div style="font-family: Georgia, serif; font-size: 18px; font-weight: bold; color: #0f172a;">%s</div>
                    <div style="margin-top: 8px; font-size: 15px; font-weight: bold; color: #881337;">&#8377;%s &nbsp;&middot;&nbsp; <span style="color:#047857;">%d piece(s) now available</span></div>
                  </div>
                  <p style="margin: 22px 0;">
                    <a href="%s" style="display:inline-block; background:#881337; color:#ffffff; text-decoration:none; padding:12px 22px; border-radius:12px; font-weight:bold; font-size:13px;">Shop Before It Sells Out &rarr;</a>
                  </p>
                  <p style="font-size: 12px; color: #64748b; margin-bottom: 0;">Small-batch artisanal weaves move swiftly. Thank you for patronizing Siya Vastra.</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                displayName,
                escapeHtml(product.getName()),
                formattedPrice,
                product.getStock(),
                escapeHtml(productUrl)
        );

        sendOrderHtmlEmail(
                toEmail,
                "Back in Stock at Siya Vastra — " + product.getName(),
                html
        );
    }

    private void sendOrderHtmlEmail(String toEmail, String subject, String htmlBody) {
        try {
            dispatchHtmlEmail(toEmail, subject, htmlBody);
            log.info("Order HTML email sent cleanly to {} [subject={}]", toEmail, subject);
        } catch (Exception e) {
            log.warn("Non-blocking email delivery warning for {} [{}]: {}", toEmail, subject, e.getMessage());
        }
    }

    void dispatchHtmlEmail(String toEmail, String subject, String htmlBody) throws Exception {
        if (hasValue(webhookUrl)) {
            sendViaWebhook(toEmail, subject, htmlBody);
            return;
        }
        if (hasValue(brevoApiKey)) {
            sendViaBrevo(toEmail, subject, htmlBody);
            return;
        }
        if (hasValue(resendApiKey)) {
            sendViaResend(toEmail, subject, htmlBody);
            return;
        }
        if (!isSmtpConfigured()) {
            throw new IllegalStateException(
                    "No HTTPS mail transport (MAIL_WEBHOOK_URL / BREVO_API_KEY / RESEND_API_KEY) or valid SMTP credentials configured."
            );
        }
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(resolveFromAddress());
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
    }

    private void sendViaWebhook(String toEmail, String subject, String htmlBody) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (hasValue(webhookSecret)) {
            payload.put("secret", webhookSecret.trim());
        }
        payload.put("from", resolveFromAddress());
        payload.put("fromName", senderName);
        payload.put("to", toEmail);
        payload.put("subject", subject);
        payload.put("html", htmlBody);

        HttpResponse<String> response = postJson(webhookUrl.trim(), Map.of(), payload, "Mail webhook");
        String respBody = response.body() != null ? response.body().trim() : "";
        if (respBody.startsWith("{")) {
            JsonNode root = objectMapper.readTree(respBody);
            if (root.has("ok") && !root.path("ok").asBoolean(true)) {
                throw new IllegalStateException("Mail webhook rejected request: " + root.path("error").asText("unknown error"));
            }
        }
    }

    private void sendViaBrevo(String toEmail, String subject, String htmlBody) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("name", senderName, "email", resolveFromAddress()));
        payload.put("to", List.of(Map.of("email", toEmail)));
        payload.put("subject", subject);
        payload.put("htmlContent", htmlBody);

        postJson("https://api.brevo.com/v3/smtp/email", Map.of("api-key", brevoApiKey.trim()), payload, "Brevo");
    }

    private void sendViaResend(String toEmail, String subject, String htmlBody) throws Exception {
        String effectiveFrom = resolveFromAddress();
        if ("noreply@siyavastra.com".equalsIgnoreCase(effectiveFrom)) {
            effectiveFrom = senderName + " <onboarding@resend.dev>";
        } else {
            effectiveFrom = senderName + " <" + effectiveFrom + ">";
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", effectiveFrom);
        payload.put("to", List.of(toEmail));
        payload.put("subject", subject);
        payload.put("html", htmlBody);

        postJson("https://api.resend.com/emails", Map.of("Authorization", "Bearer " + resendApiKey.trim()), payload, "Resend");
    }

    private HttpResponse<String> postJson(
            String url,
            Map<String, String> extraHeaders,
            Map<String, Object> payload,
            String providerName
    ) throws Exception {
        String bodyJson = objectMapper.writeValueAsString(payload);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(HTTP_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        extraHeaders.forEach(builder::header);
        HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(bodyJson)).build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(providerName + " HTTP " + response.statusCode() + ": " + truncateBody(response.body()));
        }
        return response;
    }

    private boolean isSmtpConfigured() {
        return hasValue(smtpUsername)
                && !"your-email@gmail.com".equalsIgnoreCase(smtpUsername.trim())
                && hasValue(smtpPassword)
                && !smtpPassword.trim().startsWith("CHANGE_ME");
    }

    private String resolveFromAddress() {
        return hasValue(fromAddress) ? fromAddress.trim() : "noreply@siyavastra.com";
    }

    private static boolean hasValue(String val) {
        return val != null && !val.trim().isEmpty();
    }

    private static String truncateBody(String s) {
        if (s == null) return "";
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }

    private String buildLuxuryOrderEmailHtml(
            Order order,
            boolean isSuccess,
            String headline,
            String thankYouMessage,
            String providerLabel,
            String paymentRef,
            String failureReason
    ) {
        StringBuilder itemsHtml = new StringBuilder();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                String tailoringHtml = item.getCustomizationNote() != null && !item.getCustomizationNote().isBlank()
                        ? "<div style=\"font-size:11px;color:#881337;margin-top:3px;\">Tailoring: " + escapeHtml(item.getCustomizationNote()) + "</div>"
                        : "";
                itemsHtml.append(String.format(
                        "<tr>"
                                + "<td style=\"padding:10px 0;border-bottom:1px solid #f5e1e6;vertical-align:top;\">"
                                + "<strong style=\"color:#0f172a;\">%s</strong>"
                                + "%s"
                                + "<div style=\"font-size:11px;color:#64748b;margin-top:2px;\">Qty: %d &times; &#8377;%s</div>"
                                + "</td>"
                                + "<td style=\"padding:10px 0;border-bottom:1px solid #f5e1e6;text-align:right;font-weight:bold;color:#881337;vertical-align:top;\">&#8377;%s</td>"
                                + "</tr>",
                        escapeHtml(item.getProductName()),
                        tailoringHtml,
                        item.getQuantity(),
                        item.getUnitPrice().toPlainString(),
                        item.getItemTotal().toPlainString()
                ));
            }
        }

        BigDecimal subtotal = order.getSubtotal() != null ? order.getSubtotal() : order.getTotalAmount();
        BigDecimal discount = order.getDiscountAmount() != null ? order.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal shipping = order.getShippingFee() != null ? order.getShippingFee() : BigDecimal.ZERO;

        String discountRow = discount.compareTo(BigDecimal.ZERO) > 0
                ? String.format(
                        "<tr><td style=\"padding:4px 0;color:#047857;\">Priv&eacute; Discount (%s)</td>"
                                + "<td style=\"padding:4px 0;text-align:right;color:#047857;font-weight:bold;\">-&#8377;%s</td></tr>",
                        escapeHtml(order.getCouponCode() != null ? order.getCouponCode() : "PROMO"),
                        discount.toPlainString()
                )
                : "";

        String shippingText = shipping.compareTo(BigDecimal.ZERO) == 0
                ? "<span style=\"color:#047857;font-weight:bold;\">Complimentary</span>"
                : "&#8377;" + shipping.toPlainString();

        String statusBadgeBg = isSuccess ? "#ecfdf5" : "#fef2f2";
        String statusBadgeColor = isSuccess ? "#047857" : "#b91c1c";
        String statusBadgeText = isSuccess
                ? (order.getFulfillmentStatus() != null ? order.getFulfillmentStatus().name() : "CONFIRMED")
                : "PAYMENT FAILED";

        String failureCallout = failureReason != null
                ? """
                  <div style="background:#fef2f2;border:1px solid #fecaca;border-radius:10px;padding:12px 16px;margin:16px 0;font-family:Arial,sans-serif;font-size:13px;color:#7f1d1d;">
                    <strong>Gateway Reason:</strong> %s<br/>
                    <span style="font-size:12px;color:#991b1b;">You can retry safely via Razorpay UPI/Card or choose Cash on Delivery inside My Orders or Checkout.</span>
                  </div>
                  """.formatted(escapeHtml(failureReason))
                : "";

        String orderDate = order.getCreatedAt() != null
                ? INDIA_DATE_FMT.format(order.getCreatedAt())
                : INDIA_DATE_FMT.format(Instant.now());

        String thankYouBlock = isSuccess
                ? """
                  <div style="background:#fffbeb;border:1px solid #fde68a;border-radius:12px;padding:14px 16px;margin:18px 0;font-family:Georgia,serif;font-style:italic;color:#78350f;font-size:13px;line-height:1.6;">
                    &ldquo;With heartfelt gratitude from our master weavers and atelier team &mdash; thank you for trusting Siya Vastra for your cherished wardrobe.&rdquo;
                  </div>
                  """
                : "";

        return """
            <html>
            <body style="font-family: Georgia, serif; background: #faf8f6; padding: 24px; color: #1e293b; margin: 0;">
              <div style="max-width: 620px; margin: 0 auto; background: #ffffff; border-radius: 18px; border: 1px solid #fecdd3; overflow: hidden; box-shadow: 0 10px 25px rgba(136,19,55,0.08);">
                <div style="background: linear-gradient(135deg, #4c0519, #881337); color: #ffffff; padding: 26px 28px;">
                  <div style="font-family: Arial, sans-serif; font-size: 10px; letter-spacing: 2.5px; text-transform: uppercase; color: #fde68a; font-weight: bold;">
                    Siya Vastra Couture &bull; Heritage Handlooms
                  </div>
                  <h1 style="margin: 8px 0 0 0; font-size: 24px; font-weight: normal;">%s</h1>
                </div>

                <div style="padding: 26px 28px;">
                  <p style="margin-top:0;font-size:15px;">Dear <strong>%s</strong>,</p>
                  <p style="font-family: Arial, sans-serif; font-size: 13.5px; color: #475569; line-height: 1.6;">%s</p>

                  %s
                  %s

                  <div style="background: #faf8f6; border: 1px solid #f5e1e6; border-radius: 12px; padding: 14px 16px; font-family: Arial, sans-serif; font-size: 12.5px; margin: 18px 0;">
                    <table style="width:100%%;border-collapse:collapse;">
                      <tr>
                        <td style="padding:3px 0;color:#64748b;">Order Number:</td>
                        <td style="padding:3px 0;text-align:right;font-weight:bold;color:#0f172a;">#%s</td>
                      </tr>
                      <tr>
                        <td style="padding:3px 0;color:#64748b;">Order Date:</td>
                        <td style="padding:3px 0;text-align:right;color:#0f172a;">%s IST</td>
                      </tr>
                      <tr>
                        <td style="padding:3px 0;color:#64748b;">Payment Method / Ref:</td>
                        <td style="padding:3px 0;text-align:right;color:#0f172a;">%s (%s)</td>
                      </tr>
                      <tr>
                        <td style="padding:3px 0;color:#64748b;">Status:</td>
                        <td style="padding:3px 0;text-align:right;">
                          <span style="display:inline-block;padding:3px 10px;border-radius:999px;font-size:10px;font-weight:bold;background:%s;color:%s;">%s</span>
                        </td>
                      </tr>
                    </table>
                  </div>

                  <div style="font-family: Arial, sans-serif; font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #881337; font-weight: bold; margin-bottom: 6px;">
                    Curated Order Summary
                  </div>
                  <table style="width: 100%%; border-collapse: collapse; font-family: Arial, sans-serif; font-size: 13px;">
                    %s
                  </table>

                  <table style="width: 100%%; border-collapse: collapse; font-family: Arial, sans-serif; font-size: 12.5px; margin-top: 12px;">
                    <tr>
                      <td style="padding:4px 0;color:#64748b;">Subtotal</td>
                      <td style="padding:4px 0;text-align:right;color:#0f172a;">&#8377;%s</td>
                    </tr>
                    %s
                    <tr>
                      <td style="padding:4px 0;color:#64748b;">Insured Express Shipping</td>
                      <td style="padding:4px 0;text-align:right;">%s</td>
                    </tr>
                    <tr>
                      <td style="padding-top:10px;border-top:1px solid #f5e1e6;font-weight:bold;font-size:14px;color:#0f172a;">%s</td>
                      <td style="padding-top:10px;border-top:1px solid #f5e1e6;font-weight:bold;text-align:right;color:#881337;font-size:17px;">&#8377;%s</td>
                    </tr>
                  </table>

                  <div style="margin-top: 20px; padding-top: 16px; border-top: 1px solid #f5e1e6; font-family: Arial, sans-serif; font-size: 12px; color: #475569; line-height: 1.5;">
                    <strong style="color:#0f172a;">Delivery Destination:</strong><br/>
                    %s (%s)<br/>
                    %s%s<br/>
                    %s, %s &ndash; %s
                  </div>

                  <p style="font-family: Arial, sans-serif; font-size: 11.5px; color: #94a3b8; margin-top: 22px; text-align: center;">
                    Need assistance? Visit Couture Concierge Support anytime inside your Siya Vastra account.
                  </p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                escapeHtml(headline),
                escapeHtml(order.getShippingName() != null ? order.getShippingName() : order.getUser().getUsername()),
                escapeHtml(thankYouMessage),
                failureCallout,
                thankYouBlock,
                escapeHtml(order.getOrderNumber()),
                escapeHtml(orderDate),
                escapeHtml(providerLabel),
                escapeHtml(paymentRef),
                statusBadgeBg,
                statusBadgeColor,
                statusBadgeText,
                itemsHtml.toString(),
                subtotal.toPlainString(),
                discountRow,
                shippingText,
                isSuccess ? "Grand Total Paid" : "Order Amount",
                order.getTotalAmount().toPlainString(),
                escapeHtml(order.getShippingName()),
                escapeHtml(order.getShippingPhone()),
                escapeHtml(order.getAddressLine1()),
                order.getAddressLine2() != null && !order.getAddressLine2().isBlank() ? ", " + escapeHtml(order.getAddressLine2()) : "",
                escapeHtml(order.getCity()),
                escapeHtml(order.getState()),
                escapeHtml(order.getPostalCode())
        );
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String buildOtpEmailBody(String name, String otp, int expiryMinutes) {
        String displayName = (name != null && !name.isBlank()) ? escapeHtml(name) : "Valued Patron";
        return """
            <html>
            <body style="font-family: Georgia, serif; background: #faf8f6; padding: 24px; color: #1e293b;">
              <div style="max-width: 560px; margin: 0 auto; background: #ffffff; border-radius: 18px; border: 1px solid #fecdd3; overflow: hidden;">
                <div style="background: #881337; color: #ffffff; padding: 22px 24px;">
                  <div style="font-family: Arial, sans-serif; font-size: 10px; letter-spacing: 2px; text-transform: uppercase; color: #fde68a;">Siya Vastra Couture</div>
                  <h2 style="margin: 6px 0 0 0; font-size: 22px;">Password Recovery Verification</h2>
                </div>
                <div style="padding: 26px; font-family: Arial, sans-serif; font-size: 14px; color: #334155;">
                  <p style="margin-top:0;">Dear <strong>%s</strong>,</p>
                  <p>We received a request to reset your Siya Vastra account password. Use this one-time passcode (OTP) to verify your identity:</p>
                  <div style="background: #fff1f2; border: 1px dashed #fda4af; padding: 18px; text-align: center; font-size: 32px; font-weight: bold; letter-spacing: 8px; border-radius: 12px; color: #881337; margin: 20px 0;">
                    %s
                  </div>
                  <p><strong>Valid for %d minutes.</strong> For your security, please do not share this OTP with anyone.</p>
                  <p style="color: #94a3b8; font-size: 12px; margin-top: 20px;">If you did not request a password reset, you can safely ignore this email.</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(displayName, escapeHtml(otp), expiryMinutes);
    }
}
