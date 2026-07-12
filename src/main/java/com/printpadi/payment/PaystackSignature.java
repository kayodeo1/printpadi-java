package com.printpadi.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Paystack webhook signature verification — port of
 * {@code paystack.valid_webhook_signature}: HMAC-SHA512 of the raw request body
 * keyed with the secret key, hex-encoded, compared to the
 * {@code x-paystack-signature} header in constant time.
 */
public final class PaystackSignature {

    private static final String HMAC_SHA512 = "HmacSHA512";

    private PaystackSignature() {
    }

    /** Lower-case hex HMAC-SHA512 of {@code body} keyed with {@code secretKey}. */
    public static String hexHmac(String secretKey, byte[] body) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA512);
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA512));
            byte[] digest = mac.doFinal(body == null ? new byte[0] : body);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA512 unavailable", e);
        }
    }

    /**
     * Whether {@code signatureHeader} is the valid signature of {@code body}.
     * Uses {@link MessageDigest#isEqual} for a constant-time comparison, matching
     * Django's {@code hmac.compare_digest}.
     */
    public static boolean valid(String secretKey, byte[] body, String signatureHeader) {
        if (secretKey == null || secretKey.isEmpty() || signatureHeader == null) {
            return false;
        }
        String expected = hexHmac(secretKey, body);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signatureHeader.getBytes(StandardCharsets.UTF_8));
    }
}
