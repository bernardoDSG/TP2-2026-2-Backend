package br.unitins.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MercadoPagoWebhookSignatureValidator {

    public boolean isValid(String signature, String requestId, String paymentId, String secret) {
        if (isBlank(signature) || isBlank(requestId) || isBlank(paymentId)
                || isBlank(secret) || "__UNCONFIGURED__".equals(secret.trim())) {
            return false;
        }
        String normalizedSecret = secret.trim();

        Map<String, String> fields = parseSignature(signature);
        String timestamp = fields.get("ts");
        String suppliedHash = fields.get("v1");
        if (isBlank(timestamp) || isBlank(suppliedHash)) return false;

        String manifest = "id:" + paymentId.toLowerCase(java.util.Locale.ROOT)
                + ";request-id:" + requestId + ";ts:" + timestamp + ";";
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(normalizedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = toHex(hmac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)))
                    .getBytes(StandardCharsets.US_ASCII);
            return MessageDigest.isEqual(expected,
                    suppliedHash.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Não foi possível validar a assinatura do webhook.", exception);
        }
    }

    private Map<String, String> parseSignature(String signature) {
        Map<String, String> fields = new HashMap<>();
        for (String part : signature.split(",")) {
            String[] entry = part.trim().split("=", 2);
            if (entry.length == 2) fields.put(entry[0].trim(), entry[1].trim());
        }
        return fields;
    }

    private String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) result.append(String.format("%02x", value & 0xff));
        return result.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
