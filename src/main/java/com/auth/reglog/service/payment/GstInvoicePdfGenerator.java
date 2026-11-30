package com.auth.reglog.service.payment;

import com.auth.reglog.entity.Order;
import com.auth.reglog.entity.OrderItem;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean, valid binary PDF-1.4 GST Tax Invoices without external dependencies.
 */
@Component
public class GstInvoicePdfGenerator {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.of("Asia/Kolkata"));

    public byte[] generateInvoice(Order order) {
        List<String> lines = new ArrayList<>();
        lines.add("SIYA VASTRA COUTURE PRIVATE LIMITED");
        lines.add("GST TAX INVOICE & SILK MARK CERTIFICATE RECEIPT");
        lines.add("GSTIN: 29AABCS1429B1Z5 | Silk Mark Reg: SM-IND-2026-409");
        lines.add("----------------------------------------------------------------------");
        lines.add("Invoice / Order No : #" + order.getOrderNumber());
        lines.add("Order Date         : " + (order.getCreatedAt() != null ? DATE_FMT.format(order.getCreatedAt()) : "-"));
        lines.add("Payment Status     : " + order.getStatus());
        lines.add("Fulfillment Stage  : " + (order.getFulfillmentStatus() != null ? order.getFulfillmentStatus() : "CONFIRMED"));
        lines.add("----------------------------------------------------------------------");
        lines.add("BILLED & SHIPPED TO:");
        lines.add(safe(order.getShippingName()) + "  (Phone: " + safe(order.getShippingPhone()) + ")");
        lines.add(safe(order.getAddressLine1()) + (order.getAddressLine2() != null && !order.getAddressLine2().isBlank() ? ", " + order.getAddressLine2() : ""));
        lines.add(safe(order.getCity()) + ", " + safe(order.getState()) + " - " + safe(order.getPostalCode()) + ", " + safe(order.getCountry()));
        lines.add("----------------------------------------------------------------------");
        lines.add("ITEMS:");

        int idx = 1;
        for (OrderItem item : order.getItems()) {
            String title = safe(item.getProductName());
            if (title.length() > 48) {
                title = title.substring(0, 45) + "...";
            }
            lines.add(String.format("%d. %s", idx++, title));
            lines.add(String.format("   Qty: %d  x  Rs. %,.2f  =  Rs. %,.2f",
                    item.getQuantity(), item.getUnitPrice(), item.getItemTotal()));
            if (item.getCustomizationNote() != null && !item.getCustomizationNote().isBlank()) {
                lines.add("   Tailoring Note: " + safe(item.getCustomizationNote()));
            }
        }

        BigDecimal total = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal taxableValue = total.divide(new BigDecimal("1.05"), 2, RoundingMode.HALF_UP);
        BigDecimal gstTotal = total.subtract(taxableValue);
        BigDecimal cgst = gstTotal.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        BigDecimal sgst = gstTotal.subtract(cgst);

        lines.add("----------------------------------------------------------------------");
        lines.add(String.format("Subtotal           : Rs. %,.2f", order.getSubtotal()));
        if (order.getDiscountAmount() != null && order.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            String code = order.getCouponCode() != null ? " (" + order.getCouponCode() + ")" : "";
            lines.add(String.format("Prive Discount%s : -Rs. %,.2f", code, order.getDiscountAmount()));
        }
        lines.add(String.format("White-Glove Ship   : %s",
                order.getShippingFee() != null && order.getShippingFee().compareTo(BigDecimal.ZERO) > 0
                        ? String.format("Rs. %,.2f", order.getShippingFee()) : "FREE"));
        lines.add(String.format("Taxable Value      : Rs. %,.2f", taxableValue));
        lines.add(String.format("CGST (2.5%%)        : Rs. %,.2f  |  SGST (2.5%%): Rs. %,.2f", cgst, sgst));
        lines.add(String.format("GRAND TOTAL PAID   : Rs. %,.2f (Incl. of all GST)", total));
        lines.add("----------------------------------------------------------------------");
        lines.add("Thank you for patronizing Indian handloom weavers.");
        lines.add("Computer-generated GST invoice — no physical signature required.");

        return renderSimplePdf(lines);
    }

    private String safe(String s) {
        if (s == null) return "";
        // Strip non-ASCII chars cleanly for standard WinAnsi PDF encoding
        return s.replaceAll("[^\\x20-\\x7E]", " ").trim();
    }

    private String escapePdfText(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private byte[] renderSimplePdf(List<String> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 11 Tf\n50 760 Td\n16 TL\n");
        for (int i = 0; i < Math.min(lines.size(), 42); i++) {
            String line = lines.get(i);
            if (i == 0) {
                stream.append("/F2 15 Tf\n(").append(escapePdfText(line)).append(") Tj\nT*\n/F1 10 Tf\n");
            } else {
                stream.append("(").append(escapePdfText(line)).append(") Tj\nT*\n");
            }
        }
        stream.append("ET\n");
        byte[] contentBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(baos, "%PDF-1.4\n");

        offsets.add(baos.size());
        writeAscii(baos, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(baos.size());
        writeAscii(baos, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(baos.size());
        writeAscii(baos, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n");

        offsets.add(baos.size());
        writeAscii(baos, "4 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        baos.writeBytes(contentBytes);
        writeAscii(baos, "\nendstream\nendobj\n");

        offsets.add(baos.size());
        writeAscii(baos, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        offsets.add(baos.size());
        writeAscii(baos, "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        int xrefOffset = baos.size();
        writeAscii(baos, "xref\n0 7\n0000000000 65535 f \n");
        for (Integer off : offsets) {
            writeAscii(baos, String.format("%010d 00000 n \n", off));
        }
        writeAscii(baos, "trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        return baos.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }
}
