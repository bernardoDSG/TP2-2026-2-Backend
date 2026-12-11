package br.unitins;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

import br.unitins.service.MercadoPagoWebhookSignatureValidator;

class MercadoPagoWebhookSignatureValidatorTest {

    private final MercadoPagoWebhookSignatureValidator validator =
            new MercadoPagoWebhookSignatureValidator();

    @Test
    void validatesMercadoPagoManifestSignature() throws Exception {
        String secret = "local-webhook-secret";
        String manifest = "id:12345;request-id:req-abc;ts:1704908010;";
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String hash = HexFormat.of().formatHex(hmac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));

        assertTrue(validator.isValid("ts=1704908010,v1=" + hash,
                "req-abc", "12345", secret));
        assertFalse(validator.isValid("ts=1704908010,v1=" + hash,
                "req-other", "12345", secret));
        assertFalse(validator.isValid("ts=1704908010,v1=" + hash,
                "req-abc", "12345", "__UNCONFIGURED__"));
    }
}
