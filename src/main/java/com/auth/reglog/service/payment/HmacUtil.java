package com.auth.reglog.service.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Constant-time HMAC-SHA256 verification helper for payment gateway signatures and webhooks.
 */
public final class HmacUtil {

    private HmacUtil() {}

    public static String hmacSha256Hex(String data, String secret) {
        byte[] digest = computeHmac(data, secret);
        return HexFormat.of().formatHex(digest);
    }

    public static String hmacSha256Base64(String data, String secret) {
        byte[] digest = computeHmac(data, secret);
        return Base64.getEncoder().encodeToString(digest);
    }

    public static boolean secureEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(
            a.getBytes(StandardCharsets.UTF_8),
            b.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static byte[] computeHmac(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", ex);
        }
    }
}
