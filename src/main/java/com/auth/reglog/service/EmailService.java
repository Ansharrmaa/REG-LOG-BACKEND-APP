package com.auth.reglog.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Email service backed by Spring Mail / Jakarta Mail.
 * Configure SMTP credentials via environment variables.
 *
 * In automated tests, this bean is replaced by a mock.
 * Real email delivery requires valid SMTP configuration in the environment.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Send the OTP to the user's registered email address.
     *
     * @param toEmail        recipient email
     * @param recipientName  recipient's full name (for personalization)
     * @param otp            the raw 6-digit OTP (not logged in production)
     * @param expiryMinutes  OTP validity in minutes
     */
    public void sendOtpEmail(String toEmail, String recipientName, String otp, int expiryMinutes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Your Password Recovery OTP");
            helper.setText(buildOtpEmailBody(recipientName, otp, expiryMinutes), true);

            mailSender.send(message);
        } catch (Exception e) {
            // Re-throw so AuthService can handle the failure safely
            throw new RuntimeException("Failed to send OTP email: " + e.getMessage(), e);
        }
    }

    /**
     * Sends an HTML order receipt email when an order is confirmed/paid.
     * Failures are logged cleanly so SMTP availability never blocks checkout.
     */
    public void sendOrderConfirmationEmail(com.auth.reglog.entity.Order order) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        sendOrderHtmlEmail(
                order.getUser().getEmail(),
                "Siya Vastra Order Confirmed — #" + order.getOrderNumber(),
                buildOrderReceiptHtml(order, "Order Confirmed — Thank You!",
                        "Your handcrafted Siya Vastra selections have been confirmed and queued at our atelier.")
        );
    }

    /**
     * Sends an HTML order tracking / cancellation update email.
     */
    public void sendOrderStatusUpdateEmail(com.auth.reglog.entity.Order order, String headline, String summary) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) {
            return;
        }
        sendOrderHtmlEmail(
                order.getUser().getEmail(),
                "Siya Vastra Order Update — #" + order.getOrderNumber() + " (" + headline + ")",
                buildOrderReceiptHtml(order, headline, summary)
        );
    }

    /**
     * Sends a non-blocking concierge reply email when an admin responds to a customer ticket.
     */
    public void sendSupportTicketReplyEmail(com.auth.reglog.entity.SupportTicket ticket) {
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

    private void sendOrderHtmlEmail(String toEmail, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Order HTML email sent cleanly to {} [subject={}]", toEmail, subject);
        } catch (Exception e) {
            log.warn("Non-blocking SMTP delivery warning for {} [{}]: {}", toEmail, subject, e.getMessage());
        }
    }

    private String buildOrderReceiptHtml(com.auth.reglog.entity.Order order, String headline, String summary) {
        StringBuilder itemsHtml = new StringBuilder();
        for (com.auth.reglog.entity.OrderItem item : order.getItems()) {
            itemsHtml.append(String.format(
                    "<tr><td style=\"padding:8px 0;border-bottom:1px solid #f5e1e6;\"><strong>%s</strong> (Qty %d)</td>"
                            + "<td style=\"padding:8px 0;border-bottom:1px solid #f5e1e6;text-align:right;\">&#8377;%s</td></tr>",
                    escapeHtml(item.getProductName()), item.getQuantity(), item.getItemTotal().toPlainString()
            ));
        }
        return """
            <html>
            <body style="font-family: Georgia, serif; background: #faf8f6; padding: 24px; color: #1e293b;">
              <div style="max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 16px; border: 1px solid #fecdd3; overflow: hidden;">
                <div style="background: #881337; color: #ffffff; padding: 20px 24px;">
                  <div style="font-size: 11px; letter-spacing: 2px; text-transform: uppercase; color: #fde68a;">Siya Vastra Couture</div>
                  <h2 style="margin: 6px 0 0 0; font-size: 22px;">%s</h2>
                </div>
                <div style="padding: 24px;">
                  <p>Dear %s,</p>
                  <p style="font-family: Arial, sans-serif; font-size: 14px; color: #475569;">%s</p>
                  <div style="background: #fff1f2; padding: 12px 16px; border-radius: 10px; font-family: Arial, sans-serif; font-size: 13px; margin: 16px 0;">
                    <strong>Order:</strong> #%s &nbsp;|&nbsp; <strong>Stage:</strong> %s
                  </div>
                  <table style="width: 100%%; border-collapse: collapse; font-family: Arial, sans-serif; font-size: 13px;">
                    %s
                    <tr>
                      <td style="padding-top: 12px; font-weight: bold;">Grand Total Paid</td>
                      <td style="padding-top: 12px; font-weight: bold; text-align: right; color: #881337; font-size: 16px;">&#8377;%s</td>
                    </tr>
                  </table>
                  <p style="font-family: Arial, sans-serif; font-size: 12px; color: #64748b; margin-top: 20px;">
                    <strong>Delivering to:</strong> %s, %s, %s - %s
                  </p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                escapeHtml(headline),
                escapeHtml(order.getShippingName()),
                escapeHtml(summary),
                escapeHtml(order.getOrderNumber()),
                order.getFulfillmentStatus() != null ? order.getFulfillmentStatus().name() : "CONFIRMED",
                itemsHtml.toString(),
                order.getTotalAmount().toPlainString(),
                escapeHtml(order.getAddressLine1()),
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
        return """
            <html>
            <body style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;">
              <h2>Password Recovery OTP</h2>
              <p>Hello %s,</p>
              <p>You requested a password reset for your account.</p>
              <p>Your one-time password (OTP) is:</p>
              <div style="background: #f4f4f4; padding: 20px; text-align: center; font-size: 32px;
                          font-weight: bold; letter-spacing: 8px; border-radius: 8px; margin: 20px 0;">
                %s
              </div>
              <p><strong>This OTP is valid for %d minutes.</strong></p>
              <p>If you did not request this, please ignore this email. Do not share this OTP with anyone.</p>
              <hr/>
              <p style="color: #888; font-size: 12px;">This is an automated email. Please do not reply.</p>
            </body>
            </html>
            """.formatted(name, otp, expiryMinutes);
    }
}
